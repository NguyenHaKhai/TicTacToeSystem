export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '';

export const emptyBoard = (): number[][] => Array.from({ length: 3 }, () => [0, 0, 0]);

export function strTo2D(boardMess: string): number[][] {
	const values = boardMess.trim().split(/\s+/).map(Number);
	return Array.from({ length: 3 }, (_, row) => values.slice(row * 3, row * 3 + 3));
}
