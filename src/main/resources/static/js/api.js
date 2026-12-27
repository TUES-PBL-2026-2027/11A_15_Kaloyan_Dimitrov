const messageBar = document.querySelector("#message-bar");
const messageText = document.querySelector("#message-text");
const dismissButton = document.querySelector("#message-dismiss");
const HTTP_UNAUTHORIZED = 401;
const HTTP_NO_CONTENT = 204;

if (dismissButton) {
  dismissButton.addEventListener("click", () => {
    messageBar.hidden = true;
  });
}

export function showMessage(message) {
  if (messageText && messageBar) {
    messageText.textContent = message;
    messageBar.hidden = false;
  }
}

export function reportError(error) {
  console.error(error);
  showMessage(error instanceof Error ? error.message : "An unexpected error occurred.");
}

async function request(path, { method = "GET", body } = {}) {
  const options = {
    method,
    headers: { Accept: "application/json" },
    credentials: "same-origin"
  };

  if (method !== "GET" && method !== "HEAD" && method !== "OPTIONS") {
    const csrfCookie = document.cookie
      .split("; ")
      .find((cookie) => cookie.startsWith("XSRF-TOKEN="));
    if (csrfCookie) {
      options.headers["X-XSRF-TOKEN"] = decodeURIComponent(csrfCookie.slice("XSRF-TOKEN=".length));
    }
  }

  if (body !== undefined) {
    options.headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(path, options);
  } catch (error) {
    const message = "Could not reach the server. Check your connection and try again.";
    showMessage(message);
    throw new Error(message, { cause: error });
  }

  if (!response.ok) {
    let detail = `Request failed (${response.status}).`;
    try {
      const problem = await response.json();
      if (typeof problem.detail === "string" && problem.detail.trim()) {
        detail = problem.detail;
      }
    } catch (error) {
      if (!(error instanceof SyntaxError)) {
        throw error;
      }
    }
    showMessage(detail);
    if (response.status === HTTP_UNAUTHORIZED
        && path !== "/api/auth/login"
        && path !== "/api/auth/register"
        && window.location.pathname !== "/login.html") {
      window.location.assign("/login.html");
    }
    throw new Error(detail);
  }

  if (response.status === HTTP_NO_CONTENT) {
    return null;
  }

  return response.json();
}

export function get(path) {
  return request(path);
}

export function post(path, body) {
  return request(path, { method: "POST", body });
}

export function put(path, body) {
  return request(path, { method: "PUT", body });
}

export function remove(path) {
  return request(path, { method: "DELETE" });
}
