import { get, post } from "./api.js";

const authMessage = document.querySelector("#auth-message");

function showAuthMessage(message) {
  authMessage.textContent = message;
  authMessage.hidden = false;
}

get("/api/auth/csrf").catch((error) => {
  console.error(error);
  showAuthMessage(error.message);
});

const loginForm = document.querySelector("#login-form");
if (loginForm) {
  loginForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    try {
      await post("/api/auth/login", {
        username: form.elements.username.value,
        password: form.elements.password.value
      });
      window.location.assign("/");
    } catch (error) {
      showAuthMessage(error.message);
    }
  });
}

const registerForm = document.querySelector("#register-form");
if (registerForm) {
  registerForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const username = form.elements.username.value;
    const password = form.elements.password.value;
    try {
      await post("/api/auth/register", { username, password });
      await post("/api/auth/login", { username, password });
      window.location.assign("/");
    } catch (error) {
      showAuthMessage(error.message);
    }
  });
}
