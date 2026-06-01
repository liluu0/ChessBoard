const BASE_URL = (import.meta.env.VITE_API_BASE_URL || "http://localhost:8081/api/games").replace(/\/$/, "");

async function request(path, options = {}) {
  const res = await fetch(`${BASE_URL}${path}`, {
    headers: { "Content-Type": "application/json" },
    ...options
  });
  const data = await res.json();
  if (!data.success) {
    throw new Error(data.message || "请求失败");
  }
  return data.data;
}

export function createGame() {
  return request("", {
    method: "POST",
    body: JSON.stringify({ boardSize: 19 })
  });
}

export function move(gameId, row, col) {
  return request("/move", {
    method: "POST",
    body: JSON.stringify({ gameId, row, col })
  });
}

export function undo(gameId) {
  return request("/undo", {
    method: "POST",
    body: JSON.stringify({ gameId })
  });
}

export function pause(gameId) {
  return request("/pause", {
    method: "POST",
    body: JSON.stringify({ gameId })
  });
}

export function resume(gameId) {
  return request("/resume", {
    method: "POST",
    body: JSON.stringify({ gameId })
  });
}

export function refreshCommentary(gameId) {
  return request("/commentary/refresh", {
    method: "POST",
    body: JSON.stringify({ gameId })
  });
}

export function fetchTutorialTasks() {
  return request("/tutorial/tasks");
}

export function startTutorialTask(taskId) {
  return request("/tutorial/start", {
    method: "POST",
    body: JSON.stringify({ taskId })
  });
}

export function getEngineMode() {
  return request("/engine-mode");
}

export function setEngineMode(mode) {
  return request("/engine-mode", {
    method: "POST",
    body: JSON.stringify({ mode })
  });
}
