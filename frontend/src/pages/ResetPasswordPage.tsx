import { useRef, useState, type SubmitEvent } from 'react';
import { useToast } from '../context/ToastContext';
import { Link, useNavigate, useSearchParams } from '../router';

// Phase 4 — /reset-password
// Read token from useSearchParams(), show password field,
// submit POST /api/auth/reset-password { token, newPassword } -> on 200 redirect to /login?reset=success.
// No cookie handling.
export function ResetPasswordPage() {
	const [searchParams] = useSearchParams();
	const token = searchParams.get('token')?.trim() ?? '';
	const navigate = useNavigate();
	const { showToast } = useToast();

	const [newPassword, setNewPassword] = useState('');
	const [confirmPassword, setConfirmPassword] = useState('');
	const [showPassword, setShowPassword] = useState(false);
	const [passwordError, setPasswordError] = useState('');
	const [confirmError, setConfirmError] = useState('');
	const [formError, setFormError] = useState('');
	const [isSubmitting, setIsSubmitting] = useState(false);

	const passwordInputRef = useRef<HTMLInputElement | null>(null);
	const confirmInputRef = useRef<HTMLInputElement | null>(null);

	function validatePassword(value: string): string {
		if (!value) return 'Please enter a new password.';
		if (value.length < 6) {
			return 'New password must be at least 6 characters long.';
		}
		return '';
	}

	function validateConfirm(passVal: string, confirmVal: string): string {
		if (!confirmVal) return 'Please confirm your new password.';
		if (passVal !== confirmVal) {
			return 'Passwords do not match.';
		}
		return '';
	}

	async function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
		e.preventDefault();
		setFormError('');

		if (!token) {
			const missingMsg =
				'Missing password reset token. Please request a fresh password reset link.';
			setFormError(missingMsg);
			showToast(missingMsg, 'error');
			return;
		}

		const nextPassErr = validatePassword(newPassword);
		const nextConfirmErr = validateConfirm(newPassword, confirmPassword);
		setPasswordError(nextPassErr);
		setConfirmError(nextConfirmErr);

		if (nextPassErr) {
			passwordInputRef.current?.focus();
			return;
		}
		if (nextConfirmErr) {
			confirmInputRef.current?.focus();
			return;
		}

		setIsSubmitting(true);
		try {
			// Phase 4: No cookie handling
			const response = await fetch('/api/auth/reset-password', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				credentials: 'omit',
				body: JSON.stringify({
					token,
					newPassword
				})
			});

			const payload = (await response.json().catch(() => ({}))) as {
				message?: string;
			};

			if (!response.ok) {
				const errMsg =
					payload.message || 'Invalid or expired password reset token.';
				setFormError(errMsg);
				showToast(errMsg, 'error');
				return;
			}

			navigate('/login?reset=success', { replace: true });
		} catch {
			const netErr = 'Unable to connect to the server. Please try again.';
			setFormError(netErr);
			showToast(netErr, 'error');
		} finally {
			setIsSubmitting(false);
		}
	}

	return (
		<main className="app-shell auth-shell">
			<header>
				<p className="eyebrow">Tic tac toe &bull; Security</p>
				<h1>Set new password.</h1>
			</header>

			<section className="auth-card" aria-labelledby="reset-heading">
				<h2 id="reset-heading" className="visually-hidden">
					Choose a new password
				</h2>

				{!token ? (
					<div className="auth-banner auth-banner-error" role="alert">
						<p className="banner-title">Invalid reset link</p>
						<p className="banner-body">
							No reset token was found in the URL. Please request a new password reset
							email.
						</p>
						<p className="auth-footer-text">
							<Link to="/forgot-password" className="auth-link">
								Request a new reset link &rarr;
							</Link>
						</p>
					</div>
				) : (
					<>
						{formError && (
							<div className="auth-banner auth-banner-error" role="alert">
								<strong>Reset failed:</strong> {formError}
							</div>
						)}

						<form
							className="auth-form"
							method="POST"
							action="/api/auth/reset-password"
							noValidate
							onSubmit={handleSubmit}
						>
							<div className="form-field">
								<label htmlFor="reset-new-password">
									New password <span aria-hidden="true">*</span>
								</label>
								<div className="password-input-row">
									<input
										ref={passwordInputRef}
										id="reset-new-password"
										name="new-password"
										type={showPassword ? 'text' : 'password'}
										autoComplete="new-password"
										enterKeyHint="next"
										minLength={6}
										required
										value={newPassword}
										aria-invalid={Boolean(passwordError)}
										aria-describedby={
											passwordError ? 'reset-password-error' : 'reset-password-hint'
										}
										onChange={(e) => {
											setNewPassword(e.target.value);
											if (passwordError) setPasswordError('');
											if (formError) setFormError('');
										}}
										onBlur={() => {
											if (newPassword) setPasswordError(validatePassword(newPassword));
										}}
									/>
									<button
										type="button"
										className="password-toggle-btn"
										aria-pressed={showPassword}
										aria-label={showPassword ? 'Hide password' : 'Show password'}
										onClick={() => setShowPassword((prev) => !prev)}
									>
										{showPassword ? 'Hide' : 'Show'}
									</button>
								</div>
								<span id="reset-password-hint" className="field-hint">
									At least 6 characters.
								</span>
								{passwordError && (
									<span id="reset-password-error" className="field-error" role="alert">
										{passwordError}
									</span>
								)}
							</div>

							<div className="form-field">
								<label htmlFor="reset-confirm-password">
									Confirm new password <span aria-hidden="true">*</span>
								</label>
								<input
									ref={confirmInputRef}
									id="reset-confirm-password"
									name="confirm-password"
									type={showPassword ? 'text' : 'password'}
									autoComplete="new-password"
									enterKeyHint="done"
									required
									value={confirmPassword}
									aria-invalid={Boolean(confirmError)}
									aria-describedby={confirmError ? 'reset-confirm-error' : undefined}
									onChange={(e) => {
										setConfirmPassword(e.target.value);
										if (confirmError) setConfirmError('');
									}}
									onBlur={() => {
										if (confirmPassword) {
											setConfirmError(validateConfirm(newPassword, confirmPassword));
										}
									}}
								/>
								{confirmError && (
									<span id="reset-confirm-error" className="field-error" role="alert">
										{confirmError}
									</span>
								)}
							</div>

							<button type="submit" className="submit-btn" disabled={isSubmitting}>
								{isSubmitting ? 'Updating password...' : 'Update password'}
							</button>
						</form>
					</>
				)}

				<p className="auth-footer-text">
					<Link to="/login" className="auth-link">
						&larr; Back to sign in
					</Link>
				</p>
			</section>
		</main>
	);
}
