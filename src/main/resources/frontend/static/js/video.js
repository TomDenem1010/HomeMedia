const player = document.querySelector(".video-player");
const playbackError = document.getElementById("video-playback-error");

if (player && playbackError) {
    player.addEventListener("error", () => {
        playbackError.hidden = false;
    });
    if (player.error) {
        playbackError.hidden = false;
    }
}
