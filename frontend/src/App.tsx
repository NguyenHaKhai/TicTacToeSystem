import './App.css';

function App() {
	// TODO Connect to backend
	let board = [
		[0, 0, 0],
		[0, 0, 0],
		[0, 0, 0]
    
	];

	return (
		<>
			<div className="flex justify-center">
				<div className="grid grid-cols-3 gap-1">
					<div className="size-16 border border-primary"></div>
					<div className="size-16 border border-primary"></div>
					<div className="size-16 border border-primary"></div>
					<div className="size-16 border border-primary"></div>
					<div className="size-16 border border-primary"></div>
					<div className="size-16 border border-primary"></div>
					<div className="size-16 border border-primary"></div>
					<div className="size-16 border border-primary"></div>
					<div className="size-16 border border-primary"></div>
				</div>
			</div>
		</>
	);
}

export default App;
