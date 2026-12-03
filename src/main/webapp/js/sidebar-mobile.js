/* Menu lateral responsivo compartilhado pelas áreas de atleta e clube. */
(() => {
    "use strict";

    const app = document.querySelector(".app");
    if (!app) return;

    const sidebar = app.querySelector(":scope > .sidebar");
    const main = app.querySelector(":scope > .main, :scope > .main-content");
    const toggle = app.querySelector(".mobile-menu-toggle");
    const closeButton = app.querySelector(".mobile-menu-close");
    const backdrop = app.querySelector(".mobile-menu-backdrop");
    if (!sidebar || !main || !toggle || !closeButton || !backdrop) return;

    const mobile = window.matchMedia("(max-width: 720px)");
    let opened = false;

    function setOpen(value, restoreFocus = false) {
        const wasOpen = opened;
        opened = mobile.matches && value;
        app.classList.toggle("mobile-nav-open", opened);
        document.documentElement.classList.toggle("cf-mobile-nav-lock", opened);
        document.body.classList.toggle("cf-mobile-nav-lock", opened);
        toggle.setAttribute("aria-expanded", String(opened));
        main.inert = opened;

        if (opened) {
            sidebar.inert = false;
            sidebar.removeAttribute("aria-hidden");
            sidebar.setAttribute("role", "dialog");
            sidebar.setAttribute("aria-modal", "true");
            closeButton.focus({ preventScroll: true });
        } else {
            if (wasOpen && restoreFocus && mobile.matches) {
                toggle.focus({ preventScroll: true });
            } else if (mobile.matches && sidebar.contains(document.activeElement)) {
                toggle.focus({ preventScroll: true });
            }
            sidebar.inert = mobile.matches;
            if (mobile.matches) sidebar.setAttribute("aria-hidden", "true");
            else sidebar.removeAttribute("aria-hidden");
            sidebar.removeAttribute("role");
            sidebar.removeAttribute("aria-modal");
        }
    }

    toggle.addEventListener("click", () => setOpen(!opened, true));
    closeButton.addEventListener("click", () => setOpen(false, true));
    backdrop.addEventListener("click", () => setOpen(false, true));

    sidebar.addEventListener("click", event => {
        if (event.target.closest("a[href]")) setOpen(false, true);
    });

    document.addEventListener("keydown", event => {
        if (!opened) return;
        if (event.key === "Escape") {
            event.preventDefault();
            setOpen(false, true);
        } else if (event.key === "Tab") {
            const items = [...sidebar.querySelectorAll('a[href], button:not([disabled]), [tabindex="0"]')]
                .filter(item => item.getClientRects().length > 0);
            if (!items.length) return;
            const first = items[0];
            const last = items[items.length - 1];
            if (event.shiftKey && (document.activeElement === first || !sidebar.contains(document.activeElement))) {
                event.preventDefault();
                last.focus();
            } else if (!event.shiftKey && (document.activeElement === last || !sidebar.contains(document.activeElement))) {
                event.preventDefault();
                first.focus();
            }
        }
    });

    mobile.addEventListener("change", () => setOpen(false));
    // Ao voltar pelo histórico, não deixa um menu antigo aberto.
    window.addEventListener("pageshow", () => setOpen(false));
    setOpen(false);
})();
