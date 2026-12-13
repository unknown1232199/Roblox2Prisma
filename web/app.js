const $ = (selector) => document.querySelector(selector);
const $$ = (selector) => [...document.querySelectorAll(selector)];
let currentUser = null;
let toastTimer;

function showToast(message) {
  const toast = $("#toast");
  toast.textContent = message;
  toast.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.remove("show"), 2800);
}

function setPage(page) {
  if (!document.getElementById(`page-${page}`)) page = "inicio";
  $$(".page").forEach((item) => item.classList.toggle("active", item.id === `page-${page}`));
  $$("[data-page]").forEach((item) => item.classList.toggle("active", item.dataset.page === page));
  $("#breadcrumb-page").textContent = ({ inicio: "Inicio", biblioteca: "Biblioteca", laboratorio: "Rig Testing Lab", ajustes: "Ajustes" })[page];
}
function navigateFromHash() { setPage(location.hash.replace("#", "") || "inicio"); }
window.addEventListener("hashchange", navigateFromHash);
navigateFromHash();

async function apiGet(path) {
  const response = await fetch(path, { headers: { Accept: "application/json" } });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(body.detail || `Error HTTP ${response.status}`);
  return body;
}

$("#search-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const username = $("#username").value.trim();
  const button = $("#search-button");
  const feedback = $("#search-feedback");
  if (!username) return;
  button.disabled = true;
  button.textContent = "Buscando…";
  feedback.className = "feedback";
  feedback.textContent = "Consultando Roblox y recuperando los metadatos públicos…";
  try {
    const user = await apiGet(`/api/roblox/users/resolve?username=${encodeURIComponent(username)}`);
    const avatar = await apiGet(`/api/roblox/users/${user.id}/avatar`);
    currentUser = { ...user, avatar };
    $("#avatar-name").textContent = user.display_name || user.name;
    $("#avatar-subtitle").textContent = `@${user.name} · ID ${user.id}`;
    const rig = avatar.player_avatar_type || avatar.playerAvatarType || "No informado";
    const pieces = Array.isArray(avatar.assets) ? avatar.assets.length : 0;
    feedback.className = "feedback success";
    feedback.textContent = `Usuario encontrado. Tipo de avatar: ${rig}. Recursos informados: ${pieces}. Aún no se ha descargado una malla 3D.`;
    showToast("Avatar y metadatos encontrados.");
  } catch (error) {
    currentUser = null;
    feedback.className = "feedback error";
    feedback.textContent = error.message || "No se pudo completar la búsqueda.";
  } finally {
    button.disabled = false;
    button.innerHTML = 'Buscar avatar <span>→</span>';
  }
});

$("#reset-preview").addEventListener("click", () => {
  currentUser = null;
  $("#avatar-name").textContent = "Sin avatar seleccionado";
  $("#avatar-subtitle").textContent = "Busca un username para comenzar";
  $("#search-feedback").textContent = "";
  $("#username").value = "";
  showToast("Vista previa restablecida.");
});

$("#run-tests").addEventListener("click", async () => {
  const button = $("#run-tests");
  const result = $("#test-result");
  if (!currentUser) { showToast("Primero busca un usuario de Roblox."); return; }
  button.disabled = true;
  button.textContent = "Ejecutando pruebas de demostración…";
  result.innerHTML = '<span class="result-mark">…</span><div><b>Ejecutando suite de ejemplo</b><small>Esta simulación no analiza geometría real.</small></div>';
  for (const check of ["Jerarquía", "Articulaciones", "Movimiento", "Deformación", "Malla"]) {
    await new Promise((resolve) => setTimeout(resolve, 380));
    result.querySelector("small").textContent = `Comprobación ilustrativa: ${check}…`;
  }
  result.innerHTML = '<span class="result-mark">i</span><div><b>Demo completada · Sin verificación real</b><small>Falta el modelo 3D y el motor de análisis de rigging.</small></div>';
  button.disabled = false;
  button.innerHTML = 'Volver a ejecutar demo <span>→</span>';
  showToast("Simulación terminada. No equivale a una validación real.");
});

$("#theme-toggle").addEventListener("click", () => {
  document.body.classList.toggle("light");
  showToast(document.body.classList.contains("light") ? "Tema claro activado." : "Tema oscuro activado.");
});

apiGet("/api/health").then((health) => {
  const indicator = $(".server-indicator small");
  if (indicator) indicator.textContent = `API v${health.version || "0.2"} · Conectada`;
}).catch(() => {
  const indicator = $(".server-indicator b");
  if (indicator) indicator.textContent = "API sin conexión";
  $(".server-indicator i").style.background = "#ff8585";
});