export type StatusTone = 'win' | 'loss' | 'invalid' | 'draw' | 'default';

const STATUS_TONE_CLASSES: Record<StatusTone, string> = {
	win: 'text-green-400',
	loss: 'text-red-500',
	invalid: 'text-red-400',
	draw: 'text-orange-400',
	default: 'text-yellow-400'
};

export function getStatusClassName(tone: StatusTone = 'default'): string {
	return `status flex flex-col justify-center bg-black p-4 ${STATUS_TONE_CLASSES[tone]}`;
}
