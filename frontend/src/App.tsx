import { useEffect, useState } from 'react';
import './App.css';
import { MultiplayerLobby } from './components/MultiplayerLobby';
import { MultiplayerRoom } from './components/MultiplayerRoom';
import { SinglePlayerGame } from './components/SinglePlayerGame';
import type { MultiplayerMessage } from './types/game';

function App() {
	const [currentPath, setCurrentPath] = useState(window.location.pathname);
	const [mode, setMode] = useState<'single' | 'multi'>('single');
	const [createdRoom, setCreatedRoom] = useState<MultiplayerMessage | null>(null);

	const navigate = (to: string) => {
		window.history.pushState({}, '', to);
		setCurrentPath(to);
	};

	useEffect(() => {
		const handlePopState = () => {
			setCurrentPath(window.location.pathname);
		};
		window.addEventListener('popstate', handlePopState);
		return () => window.removeEventListener('popstate', handlePopState);
	}, []);

	const isGamePage = currentPath.startsWith('/game');
	const pathGameCode = currentPath.replace(/^\/game\/?/, '').split('/')[0] || '';

	if (isGamePage) {
		return (
			<MultiplayerRoom
				pathGameCode={pathGameCode}
				initialRoom={createdRoom}
				onLeave={() => {
					setCreatedRoom(null);
					navigate('/');
				}}
			/>
		);
	}

	return (
		<main className="app-shell">
			<header>
				<p className="eyebrow">Tic tac toe</p>
				<h1>Choose your opponent.</h1>
				<div className="mode-tabs">
					<button
						className={mode === 'single' ? 'active' : ''}
						onClick={() => setMode('single')}
					>
						Human vs computer
					</button>
					<button
						className={mode === 'multi' ? 'active' : ''}
						onClick={() => setMode('multi')}
					>
						Human vs human
					</button>
				</div>
			</header>

			{mode === 'single' ? (
				<SinglePlayerGame />
			) : (
				<MultiplayerLobby
					onRoomCreated={(roomData) => {
						setCreatedRoom(roomData);
						navigate('/game');
					}}
				/>
			)}
		</main>
	);
}

// export keyword: allow other file to call the function
export default App;
