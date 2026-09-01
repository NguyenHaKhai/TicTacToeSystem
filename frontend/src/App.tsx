import { useState, useEffect } from 'react';
import './App.css';

function App() {
	let [id, setId] = useState<string>();

	let [board, setBoard] = useState<number[][]>([
		[0, 0, 0],
		[0, 0, 0],
		[0, 0, 0]
	]);

	useEffect(function () {
		const controller = new AbortController();

		fetch('http://localhost:8080/start', {
			signal: controller.signal,
			method: 'POST',
			headers: {
				'Content-Type': 'application/json'
			},
			body: JSON.stringify({ start: 2 })
		})
			.then((res) => res.json())
			.then((res) => {
				setId(res.id)
				setBoard(strTo2D(res.boardMess))
			});

		return () => controller.abort();
	}, []);

	function play(index: number) {
		fetch('http://localhost:8080/move', {
			method: 'POST',
			headers: {
				'Content-Type': 'application/json'
			},

			body: JSON.stringify({
				id: id,
				boardMess: board.map((row) => row.join(' ')).join(' '),
				moveText: index
			})
		})
			.then((res) => res.json())
			.then((res) => res.boardMess)
			.then((newBoardMess) => {
				setBoard(strTo2D(newBoardMess));
			});
	}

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
		</>
	);
}

export default App;
