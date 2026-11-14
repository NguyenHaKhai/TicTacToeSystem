import { useState } from 'react';
import { API_BASE_URL, emptyBoard, strTo2D } from '../utils/board';
import { Board } from './Board';

export function SinglePlayerGame() {
	const [id, setId] = useState<string>('');
	const [board, setBoard] = useState<number[][]>(emptyBoard);
	const [gameState, setGameState] = useState<'not started' | 'started' | 'ended'>('not started');

	async function start(initialStart: number) {
		const response = await fetch(`${API_BASE_URL}/start`, {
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
		) {
			return;
		}
		setId(data.id);
		setBoard(strTo2D(data.boardMess));
		setGameState('started');
	}

	async function playSingle(index: number) {
		if (gameState === 'not started') return alert('No game is started yet');
		if (gameState === 'ended') return alert('Game ended');

		const response = await fetch(`${API_BASE_URL}/move`, {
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

	return (
		<>
			<section className="controls">
				<button onClick={() => start(1)}>Start, you go first</button>
				<button onClick={() => start(2)}>Start, computer goes first</button>
			</section>

			<p className="status flex flex-col justify-center pl-4">
				{gameState === 'started' ? 'Your move.' : 'Start a game.'}
			</p>

			<Board board={board} onCellClick={playSingle} />
		</>
	);
}
