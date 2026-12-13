const esDesarrolloLocal = ["localhost", "127.0.0.1"].includes(
    window.location.hostname
);
/// *** 
window.API_BASE_URL = esDesarrolloLocal
    ? "http://localhost:8081/api"
    : `${window.location.origin}/api`;
