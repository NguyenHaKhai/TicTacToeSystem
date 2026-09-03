import { useState, useEffect } from 'react';
import './App.css';

function App() {
	let [id, setId] = useState<string>();

	let [board, setBoard] = useState<number[][]>([
		[0, 0, 0],
		[0, 0, 0],
		[0, 0, 0]
	]);

	let [gameState, setGameState] = useState<'not started' | 'started' | 'ended'>('not started');

	// For your consideration: /new-game ?
	// FYC: rename to turn (e.g initial_turn)
	async function start(initial_start: number) {
		const response = await fetch('http://localhost:8080/start', {
			method: 'POST',
			headers: {
				'Content-Type': 'application/json'
			},
			body: JSON.stringify({ start: initial_start })
		});

		const data = await response.json();

		// Defensive programmming
		if (
			data === null ||
			typeof data !== 'object' ||
			!('id' in data) ||
			!('boardMess' in data) ||
			typeof data.id != 'string' ||
			typeof data.boardMess != 'string'
		)
			return;

		setId(data.id);
		setBoard(strTo2D(data.boardMess));
		setGameState('started');
	}

	async function play(index: number) {
		// Early return / Guard clauses
		if (gameState === 'not started') return alert('No game is started yet');
		else if (gameState === 'ended') return alert('Game ended');

		const response = await fetch('http://localhost:8080/move', {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({
				id: id,
				boardMess: board.map((row) => row.join(' ')).join(' '),
				moveText: index
			})
		});

		const data = await response.json();

		setBoard(strTo2D(data.boardMess));

		switch (data.state) {
			case 'INVALID':
				alert('Invalid, try again');
				break;
			case 'OCCUPIED':
				alert('Occupied cell, try again');
				break;
			case 'CONT':
				alert('Your turn!');
				break;
			case 'END':
				alert('Game ended');
				setGameState('ended');
				break;
			case 'WIN':
				alert('You win!!!');
				setGameState('ended');
				break;
			case 'LOST':
				alert('You lost :( ');
				setGameState('ended');
				break;
			case 'DRAW':
				alert('You drawed');
				setGameState('ended');
				break;
		}
	}

	// * UTILS
	function strTo2D(boardMess: string) {
		const size = 3; // The width of each row
		// TODO Change backend to send 2D array instead
		// 1. Split into flat array: ["1", "2", "3", ...]
		const flatArray = boardMess.split(' ');

		const numberArray = flatArray.map((str) => parseInt(str));

		// 2. Chunk into 2D array
		const arr2DBoard = Array.from({ length: size }, (_, i) =>
			numberArray.slice(i * size, (i + 1) * size)
		);

		return arr2DBoard;
	}

	// TODO For unlimited
	return (
		<>
			{/* For your consideration: Group radio button */}

			<div className="m-4 flex flex-col justify-center gap-4">
				<div className="flex flex-row justify-center gap-4">
					<button
						className="btn btn-primary"
						onClick={function () {
							start(1);
						}}
					>
						Start (You go first)
					</button>
					<button
						className="btn btn-primary"
						onClick={function () {
							start(2);
						}}
					>
						Start (AI go first)
					</button>
				</div>
				<div className="flex justify-center">
					<div className="grid grid-cols-3 gap-1">
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(1);
							}}
						>
							{board[0][0] == 1 ? 'x' : board[0][0] == 2 ? 'o' : ''}
						</button>
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(2);
							}}
						>
							{board[0][1] == 1 ? 'x' : board[0][1] == 2 ? 'o' : ''}
						</button>
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(3);
							}}
						>
							{board[0][2] == 1 ? 'x' : board[0][2] == 2 ? 'o' : ''}
						</button>
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(4);
							}}
						>
							{board[1][0] == 1 ? 'x' : board[1][0] == 2 ? 'o' : ''}
						</button>
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(5);
							}}
						>
							{board[1][1] == 1 ? 'x' : board[1][1] == 2 ? 'o' : ''}
						</button>
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(6);
							}}
						>
							{board[1][2] == 1 ? 'x' : board[1][2] == 2 ? 'o' : ''}
						</button>
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(7);
							}}
						>
							{board[2][0] == 1 ? 'x' : board[2][0] == 2 ? 'o' : ''}
						</button>
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(8);
							}}
						>
							{board[2][1] == 1 ? 'x' : board[2][1] == 2 ? 'o' : ''}
						</button>
						<button
							className="size-16 border border-primary"
							onClick={function () {
								play(9);
							}}
						>
							{board[2][2] == 1 ? 'x' : board[2][2] == 2 ? 'o' : ''}
						</button>
					</div>
				</div>
			</div>
		</>
	);
}

export default App;
