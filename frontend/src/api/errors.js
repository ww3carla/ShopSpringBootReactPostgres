// The API answers errors with { message }. Anything else (network down, 500) uses the fallback.
export function getErrorMessage(err, fallback) {
  const message = err.response?.data?.message;
  return typeof message === 'string' && message ? message : fallback;
}
