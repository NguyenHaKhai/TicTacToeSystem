import { useCallback, useEffect, useRef, useState } from 'react';
import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import './App.css';

type PlayerTurn = 'PLAYER1' | 'PLAYER2' | 'NA';
type GameState = 'INVALID' | 'OCCUPIED' | 'END' | 'CONT' | 'WIN' | 'DRAW' | 'WAITING';
type MultiplayerMessage = { id: string; state: GameState; boardMess: string; whoTurn: PlayerTurn };

const emptyBoard = () => Array.from({ length: 3 }, () => [0, 0, 0]);

function strTo2D(boardMess: string) {
	const values = boardMess.trim().split(/\s+/).map(Number);
	return Array.from({ length: 3 }, (_, row) => values.slice(row * 3, row * 3 + 3));
}

function App() {
	// Navigation / Routing
	const [currentPath, setCurrentPath] = useState(window.location.pathname);

	// Game state
	const [id, setId] = useState<string>('');
	const [board, setBoard] = useState<number[][]>(emptyBoard);
	const [gameState, setGameState] = useState<'not started' | 'started' | 'ended'>('not started');
	const [mode, setMode] = useState<'single' | 'multi'>('single');
	const [player, setPlayer] = useState<PlayerTurn>('NA');
	const [turn, setTurn] = useState<PlayerTurn>('NA');
	const [multiplayerState, setMultiplayerState] = useState<GameState>('WAITING');
	const [message, setMessage] = useState('');
	const [copied, setCopied] = useState(false);
	const [isCreating, setIsCreating] = useState(false);
	const [isJoining, setIsJoining] = useState(false);
	const [joinError, setJoinError] = useState<string | null>(null);

	const stompClient = useRef<Client | null>(null);
	const isJoiningRef = useRef<string | null>(null);

	const navigate = (to: string) => {
		window.history.pushState({}, '', to);
		setCurrentPath(to);
	};

	// LaunchedEffect: [] means run once only when the app boots up. No array: runs every update(recomposition)
	// so basically it acts as the key of LaunchedEffect
	// return: cleanup function React runs when that component is removed from the screen(unmount), or when the useEffect runs again
	useEffect(() => {
		const handlePopState = () => {
			setCurrentPath(window.location.pathname);
		};
		window.addEventListener('popstate', handlePopState);
		return () => window.removeEventListener('popstate', handlePopState);
	}, []);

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

		const client = new Client({
			webSocketFactory: () => new SockJS('http://localhost:8080/ws-tictactoe'),
			reconnectDelay: 5000,
			onConnect: () => {
				client.subscribe(`/topic/game-state/${data.id}`, (frame: IMessage) => {
					const update = JSON.parse(frame.body) as MultiplayerMessage;
					setBoard(strTo2D(update.boardMess));
					setTurn(update.whoTurn);
					setMultiplayerState(update.state);
					if (update.state === 'WIN') {
						setMessage(`${update.whoTurn} wins.`);
					} else if (update.state === 'DRAW') {
						setMessage('Draw game.');
					} else if (update.state === 'OCCUPIED') {
						setMessage('Occupied cell, try again.');
					} else if (update.state === 'INVALID') {
						setMessage('Invalid move, try again.');
					} else {
						setMessage('');
					}
				});
			}
		});

		stompClient.current?.deactivate();
		stompClient.current = client;
		client.activate();
	}, []);

	// Path parsing
	const isGamePage = currentPath.startsWith('/game');
	const pathGameCode = currentPath.replace(/^\/game\/?/, '').split('/')[0] || '';

	// Automatic join / reconnect on /game or /game/:code
	useEffect(() => {
		if (!isGamePage) return;

		// When buddy (or user) opens /game/:code
		if (pathGameCode) {
			if (id === pathGameCode && stompClient.current?.active) {
				return;
			}
			const savedRole = sessionStorage.getItem(`ttt_role_${pathGameCode}`) as PlayerTurn | null;
			if (savedRole === 'PLAYER1' || savedRole === 'PLAYER2') {
				// Reconnecting existing player (Player 1 or Player 2)
				fetch(`http://localhost:8080/boards/${pathGameCode}`)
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
				// this is what yields error: StrictMode sends the message two times: one time the game state is set to CONT
				// the second time the backend checks its already CONT -> reject player 2
				if (isJoiningRef.current === pathGameCode) {
					return;
				}
				isJoiningRef.current = pathGameCode;

				setIsJoining(true);
				setJoinError(null);
				fetch(`http://localhost:8080/join/${encodeURIComponent(pathGameCode)}`, {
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
				fetch(`http://localhost:8080/boards/${storedRoom}`)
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
	}, [isGamePage, pathGameCode, id, connectToRoom]);

	// Polling for Player 1 while WAITING for buddy to join
	useEffect(() => {
		if (multiplayerState !== 'WAITING' || !id || player !== 'PLAYER1') return;

		const interval = setInterval(async () => {
			try {
				const res = await fetch(`http://localhost:8080/boards/${id}`);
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

	// Single player methods
	async function start(initialStart: number) {
		const response = await fetch('http://localhost:8080/start', {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({ start: initialStart })
		});
		const data = await response.json();
		if (
			data === null ||
			typeof data !== 'object' ||
			!('id' in data) ||
			!('boardMess' in data) ||
			typeof data.id !== 'string' ||
			typeof data.boardMess !== 'string'
		)
			return;
		setId(data.id);
		setBoard(strTo2D(data.boardMess));
		setGameState('started');
	}

	async function playSingle(index: number) {
		if (gameState === 'not started') return alert('No game is started yet');
		if (gameState === 'ended') return alert('Game ended');
		const response = await fetch('http://localhost:8080/move', {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({
				id,
				boardMess: board.map((row) => row.join(' ')).join(' '),
				moveText: index
			})
		});
		const data = await response.json();
		setBoard(strTo2D(data.boardMess));
		switch (data.state) {
			case 'INVALID':
			case 'OCCUPIED':
				alert(data.state === 'INVALID' ? 'Invalid, try again' : 'Occupied cell, try again');
				break;
			case 'CONT':
				alert('Your turn!');
				break;
			case 'END':
			case 'WIN':
			case 'LOST':
			case 'DRAW':
				alert(data.state === 'WIN' ? 'You win!!!' : data.state);
				setGameState('ended');
				break;
		}
	}

	// Challenge a buddy (Multiplayer room creation)
	async function challengeBuddy() {
		setIsCreating(true);
		setMessage('');
		try {
			const response = await fetch('http://localhost:8080/create-room', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify({ whoFirst: 'PLAYER1', format: '3x3' })
			});
			const data = (await response.json()) as MultiplayerMessage;
			sessionStorage.setItem('ttt_active_room', data.id);
			sessionStorage.setItem(`ttt_role_${data.id}`, 'PLAYER1');
			connectToRoom(data, 'PLAYER1');
			navigate('/game');
		} catch {
			setMessage('Failed to create room. Please ensure the backend is running.');
		} finally {
			setIsCreating(false);
		}
	}

	// Multiplayer move handling
	function playMultiplayer(index: number) {
		if (!id || !stompClient.current) {
			return setMessage('Create or join a room first.');
		}
		if (multiplayerState === 'WAITING') {
			return setMessage('Waiting for your buddy to join before making a move.');
		}
		if (multiplayerState !== 'CONT') {
			return setMessage('Game is not in progress.');
		}
		if (turn !== player) {
			return setMessage(`Waiting for ${turn}.`);
		}
		stompClient.current.publish({
			destination: `/app/multiplayer-move/${id}`,
			body: JSON.stringify({
				id,
				boardMess: board.flat().join(' '),
				moveText: index,
				whoPlayed: player
			})
		});
	}

	// Copy invite URL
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

	// Leave game / Back to home
	function leaveGame() {
		stompClient.current?.deactivate();
		stompClient.current = null;
		isJoiningRef.current = null;
		sessionStorage.removeItem('ttt_active_room');
		setId('');
		setBoard(emptyBoard());
		setPlayer('NA');
		setTurn('NA');
		setMultiplayerState('WAITING');
		setMessage('');
		setJoinError(null);
		navigate('/');
	}

	// Render Game Page (/game or /game/:code)
	if (isGamePage) {
		const activeGameId = id || pathGameCode;
		const inviteUrl = activeGameId ? `${window.location.origin}/game/${activeGameId}` : '';
		const invitePath = activeGameId ? `/game/${activeGameId}` : '';

		return (
			<main className="app-shell">
				<header>
					<p className="eyebrow">Tic tac toe &bull; Multiplayer</p>
					<h1>Game Room</h1>
				</header>

				{isJoining ? (
					<p className="status">Joining room {pathGameCode}...</p>
				) : joinError ? (
					<div>
						<p className="status text-error">{joinError}</p>
						<div className="game-actions">
							<button onClick={leaveGame}>&larr; Back to Home</button>
						</div>
					</div>
				) : !activeGameId ? (
					<div>
						<p className="status">No active game room found.</p>
						<div className="game-actions">
							<button onClick={leaveGame}>&larr; Back to Home</button>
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
							<span>
								You:{' '}
								{player === 'PLAYER1'
									? 'Player 1 (X)'
									: player === 'PLAYER2'
										? 'Player 2 (O)'
										: 'Connecting...'}
							</span>
						</div>

						<p className="status">
							{message ||
								(multiplayerState === 'WAITING'
									? 'Waiting for your buddy to join... Share the URL above to start playing!'
									: multiplayerState === 'CONT'
										? turn === player
											? `Your turn! (${player === 'PLAYER1' ? 'X' : 'O'})`
											: `Waiting for ${turn === 'PLAYER1' ? 'Player 1 (X)' : 'Player 2 (O)'} to move...`
										: multiplayerState === 'WIN'
											? turn === player
												? '🎉 You win!'
												: `${turn === 'PLAYER1' ? 'Player 1 (X)' : 'Player 2 (O)'} wins!`
											: multiplayerState === 'DRAW'
												? 'Draw game!'
												: '')}
						</p>

						{multiplayerState !== 'WAITING' && (
							<div className="board">
								{board.flat().map((cell, index) => (
									<button
										key={index}
										aria-label={`Cell ${index + 1}`}
										onClick={() => playMultiplayer(index + 1)}
									>
										{cell === 1 ? 'X' : cell === 2 ? 'O' : ''}
									</button>
								))}
							</div>
						)}

						<div className="game-actions">
							<button onClick={leaveGame}>&larr; Leave game</button>
						</div>
					</>
				)}
			</main>
		);
	}

	// Render Home Page (/)
	return (
		<main className="app-shell">
			<header>
				<p className="eyebrow">Tic tac toe</p>
				<h1>Choose your opponent.</h1>
				<div className="mode-tabs">
					<button
						className={mode === 'single' ? 'active' : ''}
						onClick={() => {
							setMode('single');
							setMessage('');
						}}
					>
						Human vs computer
					</button>
					<button
						className={mode === 'multi' ? 'active' : ''}
						onClick={() => {
							setMode('multi');
							setMessage('');
						}}
					>
						Human vs human
					</button>
				</div>
			</header>

			<section className="controls">
				{mode === 'single' ? (
					<>
						<button onClick={() => start(1)}>Start, you go first</button>
						<button onClick={() => start(2)}>Start, computer goes first</button>
					</>
				) : (
					<button onClick={challengeBuddy} disabled={isCreating}>
						{isCreating ? 'Creating room...' : 'challenge a buddy'}
					</button>
				)}
			</section>

			<p className="status flex flex-col justify-center pl-4">
				{mode === 'single'
					? gameState === 'started'
						? 'Your move.'
						: 'Start a game.'
					: message || 'Click "challenge a buddy" to create a room and invite a friend.'}
			</p>

			{mode === 'single' && (
				<div className="board">
					{board.flat().map((cell, index) => (
						<button
							key={index}
							aria-label={`Cell ${index + 1}`}
							onClick={() => playSingle(index + 1)}
						>
							{cell === 1 ? 'X' : cell === 2 ? 'O' : ''}
						</button>
					))}
				</div>
			)}
		</main>
	);
}

export default App;
