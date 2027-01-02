const player = document.querySelector(".video-player");
const playbackError = document.getElementById("video-playback-error");

if (player && playbackError) {
    const panel = document.getElementById("player");
    const results = document.querySelector(".video-results");
    const title = document.getElementById("video-playing-title");
    const folder = document.getElementById("video-playing-folder");
    const cast = document.getElementById("video-playing-cast");
    const actors = document.getElementById("video-playing-actors");

    function playSelectedVideo() {
        player.volume = 0.2;
        player.play().catch(() => {
            if (player.error) playbackError.hidden = false;
        });
    }

    player.addEventListener("error", () => {
        playbackError.hidden = false;
    });

    if (player.getAttribute("src")) playSelectedVideo();

    results.addEventListener("click", event => {
        const link = event.target.closest(".video-result-link");
        if (!link || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;

        event.preventDefault();
        playbackError.hidden = true;
        title.textContent = link.textContent;
        folder.textContent = link.dataset.folder;
        actors.textContent = link.dataset.actors;
        cast.hidden = !actors.textContent;
        panel.hidden = false;

        const previous = results.querySelector(".video-result-link[aria-current]");
        previous?.removeAttribute("aria-current");
        previous?.closest("tr").classList.remove("video-selected");
        link.setAttribute("aria-current", "true");
        link.closest("tr").classList.add("video-selected");

        player.src = link.dataset.streamUrl;
        playSelectedVideo();

        if (window.location.href !== link.href) history.pushState(null, "", link.href);
        panel.scrollIntoView({block: "start"});
    });

    window.addEventListener("popstate", () => window.location.reload());
}

for (const field of document.querySelectorAll(".video-suggestions")) {
    const input = field.querySelector("[role='combobox']");
    const clear = field.querySelector(".video-filter-clear");
    const popup = field.querySelector(".video-suggestion-popup");
    const list = popup.querySelector("[role='listbox']");
    const empty = popup.querySelector(".video-suggestion-empty");
    const options = Array.from(list.querySelectorAll("[role='option']"));
    let visibleOptions = [];
    let activeOption = null;

    function highlight(option) {
        activeOption?.setAttribute("aria-selected", "false");
        activeOption = option;
        if (option) {
            option.setAttribute("aria-selected", "true");
            input.setAttribute("aria-activedescendant", option.id);
            option.scrollIntoView({block: "nearest"});
        } else {
            input.removeAttribute("aria-activedescendant");
        }
    }

    function open(query = "") {
        const match = query.trim().toLowerCase();
        visibleOptions = options.filter(option => {
            option.hidden = !option.textContent.toLowerCase().includes(match);
            return !option.hidden;
        });
        highlight(null);
        list.scrollTop = 0;
        empty.hidden = visibleOptions.length !== 0;
        popup.hidden = false;
        input.setAttribute("aria-expanded", "true");
    }

    function close() {
        highlight(null);
        popup.hidden = true;
        input.setAttribute("aria-expanded", "false");
    }

    function updateClearButton() {
        clear.hidden = input.value.length === 0;
    }

    function choose(option) {
        input.value = option.textContent;
        updateClearButton();
        input.focus();
        close();
    }

    input.addEventListener("focus", () => open());
    input.addEventListener("click", () => {
        if (popup.hidden) open();
    });
    input.addEventListener("input", () => {
        updateClearButton();
        open(input.value);
    });

    input.addEventListener("keydown", event => {
        if (event.key === "Escape" && !popup.hidden) {
            event.preventDefault();
            close();
        } else if (event.key === "Enter" && activeOption) {
            event.preventDefault();
            choose(activeOption);
        } else if (event.key === "ArrowDown" || event.key === "ArrowUp") {
            event.preventDefault();
            if (popup.hidden) open();
            if (visibleOptions.length === 0) return;

            const index = visibleOptions.indexOf(activeOption);
            const last = visibleOptions.length - 1;
            const next = event.key === "ArrowDown" ? Math.min(index + 1, last) : (index < 0 ? last : Math.max(index - 1, 0));
            highlight(visibleOptions[next]);
        }
    });

    clear.addEventListener("click", () => {
        input.value = "";
        input.focus();
        updateClearButton();
        open();
    });

    list.addEventListener("mousedown", event => {
        if (event.target.closest("[role='option']")) event.preventDefault();
    });
    list.addEventListener("click", event => {
        const option = event.target.closest("[role='option']");
        if (option) choose(option);
    });
    field.addEventListener("focusout", event => {
        if (event.relatedTarget && !field.contains(event.relatedTarget)) close();
    });
    document.addEventListener("pointerdown", event => {
        if (!field.contains(event.target)) close();
    });
    field.closest("form").addEventListener("submit", close);
    updateClearButton();
}
