import { useState, useEffect } from 'react';
import './App.css';

function App() {
	let [id, setId] = useState<string>();

	let [board, setBoard] = useState<number[][]>([
		[0, 0, 0],
		[0, 0, 0],
		[0, 0, 0]
	]);

	useEffect(() => {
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
			.then((res) => res.id)
			.then((id) => {
				fetch('http://localhost:8080/move', {
					signal: controller.signal,
					method: 'POST',
					headers: { 'Content-Type': 'application/json' },
					// TODO boardMess -> board, moveText -> movePosition, maybe change to [x, y] (something to consider)
					body: JSON.stringify({ id: id, boardMess: '2 1 0 0 0 0 0 0 0', moveText: 3 })
				}).then(() => {
					fetch('http://localhost:8080/boards/' + id, { signal: controller.signal })
						.then((res) => res.json())
						.then((result) => {
							const receivedBoard = result.boardMess;
							const size = 3; // The width of each row

							// TODO Change backend to send 2D array instead

							// 1. Split into flat array: ["1", "2", "3", ...]
							const flatArray = receivedBoard.split(' ');

							// 2. Chunk into 2D array
							const arr2DBoard = Array.from({ length: size }, (_, i) =>
								flatArray.slice(i * size, (i + 1) * size)
							);

							setBoard(arr2DBoard);
						});
				});
			});

		return () => controller.abort();
	}, []);

	// TODO For unlimited
	return (
		<>
			<div className="flex justify-center">
				<div className="grid grid-cols-3 gap-1">
					<div className="size-16 border border-primary">
						{board[0][0] == 1 ? 'x' : board[0][0] == 2 ? 'o' : ''}
					</div>
					<div className="size-16 border border-primary">
						{board[0][1] == 1 ? 'x' : board[0][1] == 2 ? 'o' : ''}
					</div>
					<div className="size-16 border border-primary">
						{board[0][2] == 1 ? 'x' : board[0][2] == 2 ? 'o' : ''}
					</div>
					<div className="size-16 border border-primary">
						{board[1][0] == 1 ? 'x' : board[1][0] == 2 ? 'o' : ''}
					</div>
					<div className="size-16 border border-primary">
						{board[1][1] == 1 ? 'x' : board[1][1] == 2 ? 'o' : ''}
					</div>
					<div className="size-16 border border-primary">
						{board[1][2] == 1 ? 'x' : board[1][2] == 2 ? 'o' : ''}
					</div>
					<div className="size-16 border border-primary">
						{board[2][0] == 1 ? 'x' : board[2][0] == 2 ? 'o' : ''}
					</div>
					<div className="size-16 border border-primary">
						{board[2][1] == 1 ? 'x' : board[2][1] == 2 ? 'o' : ''}
					</div>
					<div className="size-16 border border-primary">
						{board[2][2] == 1 ? 'x' : board[2][2] == 2 ? 'o' : ''}
					</div>
				</div>
			</div>
		</>
	);
}

export default App;
