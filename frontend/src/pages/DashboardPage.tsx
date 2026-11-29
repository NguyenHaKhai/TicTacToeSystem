import { useState } from 'react';
import { MultiplayerLobby } from '../components/MultiplayerLobby';
import { Navbar } from '../components/Navbar';
import { SinglePlayerGame } from '../components/SinglePlayerGame';
import type { MultiplayerMessage } from '../types/game';

interface DashboardPageProps {
	onRoomCreated: (roomData: MultiplayerMessage) => void;
}

export function DashboardPage({ onRoomCreated }: DashboardPageProps) {
	const [mode, setMode] = useState<'single' | 'multi'>('single');

	return (
		<main className="app-shell">
			<Navbar />
			<header>
				<p className="eyebrow">Tic tac toe</p>
				<h1>Choose your opponent.</h1>
				<div className="mode-tabs">
					<button
						type="button"
						className={mode === 'single' ? 'active' : ''}
						onClick={() => setMode('single')}
					>
						Human vs computer
					</button>
					<button
						type="button"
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
				<MultiplayerLobby onRoomCreated={onRoomCreated} />
			)}
		</main>
	);
}
