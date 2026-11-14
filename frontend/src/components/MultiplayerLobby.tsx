import { useState } from 'react';
import type { MultiplayerMessage } from '../types/game';
import { API_BASE_URL } from '../utils/board';
import { getStatusClassName } from '../utils/status';

type MultiplayerLobbyProps = {
	onRoomCreated: (roomData: MultiplayerMessage) => void;
};

export function MultiplayerLobby({ onRoomCreated }: MultiplayerLobbyProps) {
	const [isCreating, setIsCreating] = useState(false);
	const [errorMessage, setErrorMessage] = useState('');

	async function challengeBuddy() {
		setIsCreating(true);
		setErrorMessage('');
		try {
			const response = await fetch(`${API_BASE_URL}/create-room`, {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify({ whoFirst: 'PLAYER1', format: '3x3' })
			});
			const data = (await response.json()) as MultiplayerMessage;
			sessionStorage.setItem('ttt_active_room', data.id);
			sessionStorage.setItem(`ttt_role_${data.id}`, 'PLAYER1');
			onRoomCreated(data);
		} catch {
			setErrorMessage('Failed to create room. Please ensure the backend is running.');
		} finally {
			setIsCreating(false);
		}
	}

	return (
		<>
			<section className="controls">
				<button onClick={challengeBuddy} disabled={isCreating}>
					{isCreating ? 'Creating room...' : 'challenge a buddy'}
				</button>
			</section>

			<p className={getStatusClassName(errorMessage ? 'invalid' : 'default')}>
				{errorMessage || 'Click "challenge a buddy" to create a room and invite a friend.'}
			</p>
		</>
	);
}
