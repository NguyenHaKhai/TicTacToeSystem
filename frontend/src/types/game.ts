export type PlayerTurn = 'PLAYER1' | 'PLAYER2' | 'NA';

export type GameState = 'INVALID' | 'OCCUPIED' | 'END' | 'CONT' | 'WIN' | 'DRAW' | 'WAITING';

export type MultiplayerMessage = {
	id: string;
	state: GameState;
	boardMess: string;
	whoTurn: PlayerTurn;
};
