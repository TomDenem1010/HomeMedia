(() => {
    const form = document.querySelector('#comparison-form');
    const button = document.querySelector('#compare-button');
    const progress = document.querySelector('#comparison-progress');

    form?.addEventListener('submit', () => {
        button.disabled = true;
        button.textContent = 'Comparing...';
        progress.hidden = false;
        form.setAttribute('aria-busy', 'true');
    });

    window.addEventListener('pageshow', () => {
        if (!form) return;
        button.disabled = false;
        button.textContent = 'Compare locations';
        progress.hidden = true;
        form.removeAttribute('aria-busy');
    });
})();
