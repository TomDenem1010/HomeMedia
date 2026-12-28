(() => {
    const toggle = document.querySelector('.menu-toggle');
    const setCollapsed = (collapsed) => {
        document.body.classList.toggle('nav-collapsed', collapsed);
        if (toggle) {
            toggle.setAttribute('aria-expanded', String(!collapsed));
            toggle.setAttribute('aria-label', collapsed ? 'Expand navigation' : 'Collapse navigation');
        }
    };
    let collapsed = window.matchMedia('(max-width: 760px)').matches;
    try {
        const saved = localStorage.getItem('media.nav.collapsed');
        if (saved !== null) collapsed = saved === 'true';
    } catch { /* Navigation also works when storage is unavailable. */ }
    setCollapsed(collapsed);
    toggle?.addEventListener('click', () => {
        const next = !document.body.classList.contains('nav-collapsed');
        setCollapsed(next);
        try { localStorage.setItem('media.nav.collapsed', String(next)); } catch { /* Optional preference. */ }
    });
    document.querySelector('#user-search')?.addEventListener('input', (event) => {
        const query = event.target.value.trim().toLowerCase();
        let visible = 0;
        document.querySelectorAll('[data-user-row]').forEach((row) => {
            row.hidden = !row.dataset.username.includes(query);
            if (!row.hidden) visible++;
        });
        document.querySelector('#no-results').hidden = visible > 0 || !query;
    });
})();
