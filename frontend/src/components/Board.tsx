type BoardProps = {
	board: number[][];
	onCellClick: (cellIndex: number) => void;
};

export function Board({ board, onCellClick }: BoardProps) {
	return (
		<div className="board">
			{board.flat().map((cell, index) => (
				<button
					key={index}
					aria-label={`Cell ${index + 1}`}
					onClick={() => onCellClick(index + 1)}
				>
					{cell === 1 ? 'X' : cell === 2 ? 'O' : ''}
				</button>
			))}
		</div>
	);
}
