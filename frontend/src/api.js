const API_BASE = import.meta.env.VITE_API_BASE_URL || "";

export function getToken() {
  return sessionStorage.getItem("talentbridge-token");
}

export function saveSession(token, user) {
  sessionStorage.setItem("talentbridge-token", token);
  sessionStorage.setItem("talentbridge-user", JSON.stringify(user));
}

export function clearSession() {
  sessionStorage.removeItem("talentbridge-token");
  sessionStorage.removeItem("talentbridge-user");
}

export async function api(path, options = {}) {
  const headers = new Headers(options.headers || {});
  const token = getToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  if (options.body && !(options.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
    body: options.body && !(options.body instanceof FormData)
      ? JSON.stringify(options.body)
      : options.body
  });
  if (!response.ok) {
    const body = await response.json().catch(() => null);
    throw new Error(body?.message || `Request failed (${response.status}).`);
  }
  if (response.status === 204) return null;
  return response.json();
}

export async function download(path, filename) {
  const headers = new Headers();
  const token = getToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  const response = await fetch(`${API_BASE}${path}`, { headers });
  if (!response.ok) {
    const body = await response.json().catch(() => null);
    throw new Error(body?.message || `Download failed (${response.status}).`);
  }
  const url = URL.createObjectURL(await response.blob());
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}
