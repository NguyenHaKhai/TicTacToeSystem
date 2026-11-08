import { useEffect, useRef, useState } from 'react';
import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import './App.css';

/* 

public enum Day {
    SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY
}

void printDay(Day day) {
}

printDay(Day.SUNDAY)

*/

// TODO: implement /api

type PlayerTurn = 'PLAYER1' | 'PLAYER2' | 'NA';
type GameState = 'INVALID' | 'OCCUPIED' | 'END' | 'CONT' | 'WIN' | 'DRAW' | 'WAITING';
type MultiplayerMessage = { id: string; state: GameState; boardMess: string; whoTurn: PlayerTurn };

const emptyBoard = () => Array.from({ length: 3 }, () => [0, 0, 0]);

function App() {
	const [id, setId] = useState<string>();
	const [board, setBoard] = useState<number[][]>(emptyBoard);
	const [gameState, setGameState] = useState<'not started' | 'started' | 'ended'>('not started');
	const [mode, setMode] = useState<'single' | 'multi'>('single');
	const [roomCode, setRoomCode] = useState('');
	const [player, setPlayer] = useState<PlayerTurn>('NA');
	const [turn, setTurn] = useState<PlayerTurn>('NA');
	const [multiplayerState, setMultiplayerState] = useState<GameState>('WAITING');
	const [message, setMessage] = useState('');
	const stompClient = useRef<Client | null>(null);

	useEffect(() => () => { stompClient.current?.deactivate(); }, []);

	async function start(initialStart: number) {
		const response = await fetch('http://localhost:8080/start', {
			method: 'POST', headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({ start: initialStart })
		});
		const data = await response.json();
		if (data === null || typeof data !== 'object' || !('id' in data) || !('boardMess' in data) || typeof data.id !== 'string' || typeof data.boardMess !== 'string') return;
		setId(data.id); setBoard(strTo2D(data.boardMess)); setGameState('started');
	}

	async function play(index: number) {
		if (mode === 'multi') return playMultiplayer(index);
		if (gameState === 'not started') return alert('No game is started yet');
		if (gameState === 'ended') return alert('Game ended');
		const response = await fetch('http://localhost:8080/move', {
			method: 'POST', headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({ id, boardMess: board.map((row) => row.join(' ')).join(' '), moveText: index })
		});
		const data = await response.json();
		setBoard(strTo2D(data.boardMess));
		switch (data.state) {
			case 'INVALID': case 'OCCUPIED': alert(data.state === 'INVALID' ? 'Invalid, try again' : 'Occupied cell, try again'); break;
			case 'CONT': alert('Your turn!'); break;
			case 'END': case 'WIN': case 'LOST': case 'DRAW': alert(data.state === 'WIN' ? 'You win!!!' : data.state); setGameState('ended'); break;
		}
	}

	async function createRoom() {
		const response = await fetch('http://localhost:8080/create-room', {
			method: 'POST', headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({ whoFirst: 'PLAYER1', format: '3x3' })
		});
		const data = await response.json() as MultiplayerMessage;
		setRoomCode(data.id); setMessage(`Room created: ${data.id}`); connectToRoom(data, 'PLAYER1');
	}

	async function joinRoom() {
		if (!roomCode.trim()) return setMessage('Enter a room code first.');
		const response = await fetch(`http://localhost:8080/join/${encodeURIComponent(roomCode.trim())}`, { method: 'POST' });
		const data = await response.json() as MultiplayerMessage;
		if (data.state === 'INVALID') return setMessage(data.boardMess);
		connectToRoom(data, 'PLAYER2');
	}

	function connectToRoom(data: MultiplayerMessage, assignedPlayer: PlayerTurn) {
		setId(data.id); setPlayer(assignedPlayer); setTurn(data.whoTurn); setBoard(strTo2D(data.boardMess)); setMultiplayerState(data.state); setMessage('');
		const ws = new WebSocket("http://localhost:8080/ws-tictactoe")

		const client = new Client({
			webSocketFactory: () => new SockJS('http://localhost:8080/ws-tictactoe'),
			reconnectDelay: 5000,
			onConnect: () => client.subscribe(`/topic/game-state/${data.id}`, (frame: IMessage) => {
				const update = JSON.parse(frame.body) as MultiplayerMessage;
				setBoard(strTo2D(update.boardMess)); setTurn(update.whoTurn); setMultiplayerState(update.state);
				if (update.state === 'WIN') setMessage(`${update.whoTurn} wins.`);
				if (update.state === 'DRAW') setMessage('Draw game.');
			})
		});
		stompClient.current?.deactivate(); stompClient.current = client; client.activate();
	}

	function playMultiplayer(index: number) {
        if(multiplayerState === "WAITING") 		stompClient?.current?.publish({ destination: `/app/multiplayer-move/${id}`, body: JSON.stringify({ id, boardMess: board.flat().join(' '), moveText: index, whoPlayed: player }) });
        else{
            //  || multiplayerState !== 'CONT' : consider adding this: I added it again yeah
            if (!id || !stompClient.current || multiplayerState !== 'CONT') return setMessage('Create or join a room first.');
            if (turn !== player) return setMessage(`Waiting for ${turn}.`);
            stompClient.current.publish({ destination: `/app/multiplayer-move/${id}`, body: JSON.stringify({ id, boardMess: board.flat().join(' '), moveText: index, whoPlayed: player }) });
        }
        
	}

	function strTo2D(boardMess: string) {
		const values = boardMess.trim().split(/\s+/).map(Number);
		return Array.from({ length: 3 }, (_, row) => values.slice(row * 3, row * 3 + 3));
	}

	return <main className="app-shell">
		<header><p className="eyebrow">Tic tac toe</p><h1>Choose your opponent.</h1><div className="mode-tabs">
			<button className={mode === 'single' ? 'active' : ''} onClick={() => setMode('single')}>Human vs computer</button>
			<button className={mode === 'multi' ? 'active' : ''} onClick={() => setMode('multi')}>Human vs human</button>
		</div></header>
		<section className="controls">
			{mode === 'single' ? <><button onClick={() => start(1)}>Start, you go first</button><button onClick={() => start(2)}>Start, computer goes first</button></> : <>
				<button onClick={createRoom}>Create room as Player 1</button><label><span>Room code</span><input value={roomCode} onChange={(event) => setRoomCode(event.target.value)} /><button onClick={joinRoom}>Join as Player 2</button></label>
			</>}
		</section>
		<p className="status flex flex-col justify-center pl-4">{mode === 'multi' ? (message || (id ? `Room ${id}. You are ${player}. ${turn} to move.` : 'Create a room or join one.')) : gameState === 'started' ? 'Your move.' : 'Start a game.'}</p>
		<div className="board">{board.flat().map((cell, index) => <button key={index} aria-label={`Cell ${index + 1}`} onClick={() => play(index + 1)}>{cell === 1 ? 'X' : cell === 2 ? 'O' : ''}</button>)}</div>
	</main>;
}

export default App;
