import { useCallback, useEffect, useRef, useState } from 'react';
import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { GameState, MultiplayerMessage, PlayerTurn } from '../types/game';
import { apiFetch } from '../utils/api';
import { API_BASE_URL, emptyBoard, strTo2D } from '../utils/board';
import { getStatusClassName, type StatusTone } from '../utils/status';
import { Board } from './Board';
import { Navbar } from './Navbar';

type MultiplayerRoomProps = {
	pathGameCode: string;
	initialRoom?: MultiplayerMessage | null;
	onLeave: () => void;
};

function formatPlayerLabel(player: PlayerTurn): string {
	if (player === 'PLAYER1') return 'Player 1 (X)';
	if (player === 'PLAYER2') return 'Player 2 (O)';
	return 'Connecting...';
}

function getRoomStatusText(
	message: string,
	multiplayerState: GameState,
	turn: PlayerTurn,
	player: PlayerTurn
): string {
	if (message) return message;
	if (multiplayerState === 'WAITING') {
		return 'Waiting for your buddy to join... Share the URL above to start playing!';
	}
	if (multiplayerState === 'CONT') {
		if (turn === player) {
			return `Your turn! (${player === 'PLAYER1' ? 'X' : 'O'})`;
		}
		return `Waiting for ${formatPlayerLabel(turn)} to move...`;
	}
	if (multiplayerState === 'WIN') {
		return turn === player ? '🎉 You win!' : `${formatPlayerLabel(turn)} wins!`;
	}
	if (multiplayerState === 'DRAW') {
		return 'Draw game!';
	}
	return '';
}

export function MultiplayerRoom({ pathGameCode, initialRoom, onLeave }: MultiplayerRoomProps) {
	const [id, setId] = useState<string>('');
	const [board, setBoard] = useState<number[][]>(emptyBoard);
	const [player, setPlayer] = useState<PlayerTurn>('NA');
	const [turn, setTurn] = useState<PlayerTurn>('NA');
	const [multiplayerState, setMultiplayerState] = useState<GameState>('WAITING');
	const [message, setMessage] = useState('');
	const [statusTone, setStatusTone] = useState<StatusTone>('default');
	const [copied, setCopied] = useState(false);
	const [isJoining, setIsJoining] = useState(false);
	const [joinError, setJoinError] = useState<string | null>(null);

	const stompClient = useRef<Client | null>(null);
	const isJoiningRef = useRef<string | null>(null);

	useEffect(() => {
		return () => {
			stompClient.current?.deactivate();
		};
	}, []);

	const connectToRoom = useCallback((data: MultiplayerMessage, assignedPlayer: PlayerTurn) => {
		setId(data.id);
		setPlayer(assignedPlayer);
		setTurn(data.whoTurn);
		setBoard(strTo2D(data.boardMess));
		setMultiplayerState(data.state);
		setMessage('');
		setStatusTone('default');

		const wsEndpoint = API_BASE_URL ? `${API_BASE_URL}/ws-tictactoe` : '/ws-tictactoe';
		const client = new Client({
			webSocketFactory: () => new SockJS(wsEndpoint),
			reconnectDelay: 5000,
			onConnect: () => {
				client.subscribe(`/topic/game-state/${data.id}`, (frame: IMessage) => {
					const update = JSON.parse(frame.body) as MultiplayerMessage;
					if (update.state === 'OCCUPIED' || update.state === 'INVALID') {
						return;
					}
					setBoard(strTo2D(update.boardMess));
					setTurn(update.whoTurn);
					setMultiplayerState(update.state);
					if (update.state === 'WIN') {
						setMessage(`${update.whoTurn} wins.`);
						setStatusTone(update.whoTurn === assignedPlayer ? 'win' : 'loss');
					} else if (update.state === 'DRAW') {
						setMessage('Draw game.');
						setStatusTone('draw');
					} else {
						setMessage('');
						setStatusTone('default');
					}
				});

				client.subscribe('/user/queue/errors', (frame: IMessage) => {
					const error = JSON.parse(frame.body) as MultiplayerMessage;
					if (/^[012](\s+[012]){8}$/.test(error.boardMess?.trim() ?? '')) {
						setBoard(strTo2D(error.boardMess));
					}
					if (error.state === 'OCCUPIED') {
						setMessage('Occupied cell, try again.');
						setStatusTone('invalid');
					} else if (error.state === 'INVALID') {
						if (error.whoTurn === 'PLAYER1' || error.whoTurn === 'PLAYER2') {
							setTurn(error.whoTurn);
						}
						setMessage('Invalid move, try again.');
						setStatusTone('invalid');
					} else if (error.state === 'WAITING') {
						setMessage('Waiting for your buddy to join before making a move.');
						setStatusTone('invalid');
					} else {
						setMessage('Game is not in progress.');
						setStatusTone('invalid');
					}
				});
			}
		});

		stompClient.current?.deactivate();
		stompClient.current = client;
		client.activate();
	}, []);

	// Automatic join / reconnect on /game or /game/:code
	useEffect(() => {
		if (!pathGameCode && initialRoom) {
			if (id !== initialRoom.id || !stompClient.current?.active) {
				connectToRoom(initialRoom, 'PLAYER1');
			}
			return;
		}

		// When buddy (or user) opens /game/:code
		if (pathGameCode) {
			if (id === pathGameCode && stompClient.current?.active) {
				return;
			}
			const savedRole = sessionStorage.getItem(`ttt_role_${pathGameCode}`) as PlayerTurn | null;
			if (savedRole === 'PLAYER1' || savedRole === 'PLAYER2') {
				apiFetch(`/boards/${pathGameCode}`)
					.then((res) => (res.ok ? res.json() : null))
					.then((info) => {
						if (!info) {
							setJoinError('Room not found.');
							return;
						}
						connectToRoom(
							{
								id: pathGameCode,
								state: info.gamestate,
								boardMess: info.boardMess,
								whoTurn: 'PLAYER1'
							},
							savedRole
						);
					})
					.catch(() => setJoinError('Failed to load room details.'));
			} else {
				// Prevent duplicate /join requests (e.g. React StrictMode double mount or re-renders)
				if (isJoiningRef.current === pathGameCode) {
					return;
				}
				isJoiningRef.current = pathGameCode;

				setIsJoining(true);
				setJoinError(null);
				apiFetch(`/join/${encodeURIComponent(pathGameCode)}`, {
					method: 'POST'
				})
					.then((res) => res.json())
					.then((data: MultiplayerMessage) => {
						if (data.state === 'INVALID') {
							setJoinError(
								data.boardMess || 'Cannot join room. Game may already be full or invalid.'
							);
							isJoiningRef.current = null;
						} else {
							sessionStorage.setItem('ttt_active_room', data.id);
							sessionStorage.setItem(`ttt_role_${data.id}`, 'PLAYER2');
							connectToRoom(data, 'PLAYER2');
						}
					})
					.catch(() => {
						setJoinError('Error connecting to game server.');
						isJoiningRef.current = null;
					})
					.finally(() => setIsJoining(false));
			}
			return;
		}

		// When on /game (e.g. reload or direct access)
		if (!id) {
			const storedRoom = sessionStorage.getItem('ttt_active_room');
			if (storedRoom) {
				const savedRole =
					(sessionStorage.getItem(`ttt_role_${storedRoom}`) as PlayerTurn) || 'PLAYER1';
				apiFetch(`/boards/${storedRoom}`)
					.then((res) => (res.ok ? res.json() : null))
					.then((info) => {
						if (info) {
							connectToRoom(
								{
									id: storedRoom,
									state: info.gamestate,
									boardMess: info.boardMess,
									whoTurn: 'PLAYER1'
								},
								savedRole
							);
						}
					})
					.catch(() => setMessage('Could not restore game session.'));
			}
		}
	}, [pathGameCode, initialRoom, id, connectToRoom]);

	// Polling for Player 1 while WAITING for buddy to join
	useEffect(() => {
		if (multiplayerState !== 'WAITING' || !id || player !== 'PLAYER1') return;

		const interval = setInterval(async () => {
			try {
				const res = await apiFetch(`/boards/${id}`);
				if (res.ok) {
					const data = await res.json();
					if (data.gamestate === 'CONT') {
						setMultiplayerState('CONT');
						setTurn('PLAYER1');
						if (data.boardMess) {
							setBoard(strTo2D(data.boardMess));
						}
					}
				}
			} catch {
				// Ignore polling network issues
			}
		}, 1000);

		return () => clearInterval(interval);
	}, [multiplayerState, id, player]);

	function playMultiplayer(index: number) {
		if (!id || !stompClient.current) {
			setStatusTone('invalid');
			return setMessage('Create or join a room first.');
		}
		if (!stompClient.current.connected) {
			setStatusTone('invalid');
			return setMessage('Connecting to game server, please wait.');
		}
		if (multiplayerState === 'WAITING') {
			setStatusTone('invalid');
			return setMessage('Waiting for your buddy to join before making a move.');
		}
		if (multiplayerState !== 'CONT') {
			setStatusTone('invalid');
			return setMessage('Game is not in progress.');
		}
		if (player !== 'PLAYER1' && player !== 'PLAYER2') {
			setStatusTone('invalid');
			return setMessage('Invalid move, try again.');
		}
		if (turn !== player) {
			setStatusTone('invalid');
			return setMessage(`Waiting for ${turn}.`);
		}
		const flatBoard = board.flat();
		if (!Number.isInteger(index) || index < 1 || index > flatBoard.length) {
			setStatusTone('invalid');
			return setMessage('Invalid move, try again.');
		}
		if (flatBoard[index - 1] !== 0) {
			setStatusTone('invalid');
			return setMessage('Occupied cell, try again.');
		}
		stompClient.current.publish({
			destination: `/app/multiplayer-move/${id}`,
			body: JSON.stringify({
				id,
				boardMess: flatBoard.join(' '),
				moveText: index,
				whoPlayed: player
			})
		});
	}

	async function copyInviteLink() {
		const targetId = id || pathGameCode;
		if (!targetId) return;
		const fullUrl = `${window.location.origin}/game/${targetId}`;
		try {
			await navigator.clipboard.writeText(fullUrl);
			setCopied(true);
			setTimeout(() => setCopied(false), 2000);
		} catch {
			const input = document.createElement('input');
			input.value = fullUrl;
			document.body.appendChild(input);
			input.select();
			document.execCommand('copy');
			document.body.removeChild(input);
			setCopied(true);
			setTimeout(() => setCopied(false), 2000);
		}
	}

	function leaveGame() {
		stompClient.current?.deactivate();
		stompClient.current = null;
		isJoiningRef.current = null;
		sessionStorage.removeItem('ttt_active_room');
		onLeave();
	}

	const activeGameId = id || pathGameCode;
	const inviteUrl = activeGameId ? `${window.location.origin}/game/${activeGameId}` : '';
	const invitePath = activeGameId ? `/game/${activeGameId}` : '';

	return (
		<main className="app-shell">
			<Navbar />
			<header>
				<p className="eyebrow">Tic tac toe &bull; Multiplayer</p>
				<h1>Game Room</h1>
			</header>

			{isJoining ? (
				<p className={getStatusClassName('default')}>Joining room {pathGameCode}...</p>
			) : joinError || !activeGameId ? (
				<div>
					{/* 'invalid' (red): visiting a real room link, but the backend rejects it (e.g. room full/not found)
					    'default' (yellow): neutral notice when no room ID exists at /game */}
					<p className={getStatusClassName(joinError ? 'invalid' : 'default')}>
						{joinError || 'No active game room found.'}
					</p>
					<div className="game-actions">
						<button type="button" onClick={leaveGame}>
							&larr; Back to Dashboard
						</button>
					</div>
				</div>
			) : (
				<>
					{player === 'PLAYER1' && (
						<div className="invite-box">
							<p className="invite-label">Share this link with your buddy to play:</p>
							<div className="invite-row">
								<input
									type="text"
									readOnly
									value={inviteUrl}
									onClick={(e) => (e.target as HTMLInputElement).select()}
								/>
								<button type="button" onClick={copyInviteLink}>
									{copied ? 'Copied!' : 'Copy link'}
								</button>
							</div>
							<p className="invite-path-hint">
								Buddy URL: <code>{invitePath}</code>
							</p>
						</div>
					)}

					<div className="room-badge">
						<span>Room: {activeGameId.slice(0, 8)}...</span>
						<span>&bull;</span>
						<span>You: {formatPlayerLabel(player)}</span>
					</div>

					<p className={getStatusClassName(statusTone)}>
						{getRoomStatusText(message, multiplayerState, turn, player)}
					</p>

					{multiplayerState !== 'WAITING' && (
						<Board board={board} onCellClick={playMultiplayer} />
					)}

					<div className="game-actions">
						<button type="button" onClick={leaveGame}>
							&larr; Leave game
						</button>
					</div>
				</>
			)}
		</main>
	);
}
