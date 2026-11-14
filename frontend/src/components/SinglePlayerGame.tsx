import { useState } from 'react';
import { API_BASE_URL, emptyBoard, strTo2D } from '../utils/board';
import { getStatusClassName, type StatusTone } from '../utils/status';
import { Board } from './Board';

const END_STATE_TONES: Record<string, StatusTone> = {
	WIN: 'win',
	LOST: 'loss',
	DRAW: 'draw'
};

export function SinglePlayerGame() {
	const [id, setId] = useState<string>('');
	const [board, setBoard] = useState<number[][]>(emptyBoard);
	const [gameState, setGameState] = useState<'not started' | 'started' | 'ended'>('not started');
	const [status, setStatus] = useState<{ message: string; tone: StatusTone }>({
		message: 'Start a game.',
		tone: 'default'
	});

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
		setStatus({ message: 'Your move.', tone: 'default' });
	}

	async function playSingle(index: number) {
		if (gameState === 'not started') {
			setStatus({ message: 'No game is started yet', tone: 'invalid' });
			return;
		}
		if (gameState === 'ended') {
			setStatus({ message: 'Game ended', tone: 'invalid' });
			return;
		}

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
				setStatus({
					message: data.state === 'INVALID' ? 'Invalid, try again' : 'Occupied cell, try again',
					tone: 'invalid'
				});
				break;
			case 'CONT':
				setStatus({ message: 'Your turn!', tone: 'default' });
				break;
			case 'END':
			case 'WIN':
			case 'LOST':
			case 'DRAW':
				setStatus({
					message: data.state === 'WIN' ? 'You win!!!' : data.state,
					tone: END_STATE_TONES[data.state] ?? 'default'
				});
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

			<p className={getStatusClassName(status.tone)}>{status.message}</p>

			<Board board={board} onCellClick={playSingle} />
		</>
	);
}
