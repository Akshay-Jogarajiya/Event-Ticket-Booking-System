const base = import.meta.env.VITE_API_BASE ?? '';

export class ApiError extends Error {
  constructor(status, message, fieldErrors) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors ?? {};
  }
}

export function errorText(error) {
  if (error instanceof ApiError) return error.message;
  return 'The booking service is not reachable. Start the backend on port 8080.';
}

export async function api(path, { method = 'GET', body, token } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${base}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch (cause) {
    throw new Error('network', { cause });
  }

  if (response.status === 204) return null;

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!response.ok) {
    const offline = response.status >= 500 && !data?.message;
    throw new ApiError(
      response.status,
      offline
        ? 'The booking service is not reachable. Start the backend on port 8080.'
        : data?.message || 'The request could not be completed.',
      data?.fieldErrors,
    );
  }
  return data;
}

export function withSeconds(value) {
  if (!value) return value;
  return value.length === 16 ? `${value}:00` : value;
}

export function searchPath(filters) {
  const params = new URLSearchParams();
  const entries = {
    name: filters.name?.trim(),
    venue: filters.venue?.trim(),
    category: filters.category,
    from: withSeconds(filters.from),
    to: withSeconds(filters.to),
    minPrice: filters.minPrice,
    maxPrice: filters.maxPrice,
  };
  Object.entries(entries).forEach(([key, value]) => {
    if (value !== undefined && value !== null && String(value).trim() !== '') {
      params.set(key, String(value).trim());
    }
  });
  const query = params.toString();
  return query ? `/api/events/search?${query}` : '/api/events/search';
}
