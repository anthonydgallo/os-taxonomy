// Resume at a stable teaching step, never in the middle of an animation.
function checkpoint(snapshot, restore) {
    const key = 'lesson-v1:' + location.pathname
    function saveCheckpoint() {
        if (window.restarting) return
        const value = snapshot()
        if (value) localStorage.setItem(key, JSON.stringify(value))
        else localStorage.removeItem(key)
    }
    try {
        const value = JSON.parse(localStorage.getItem(key))
        if (value) restore(value)
    } catch {
        localStorage.removeItem(key)
        location.reload()
        return
    }
    window.saveCheckpoint = saveCheckpoint
    document.addEventListener("click", () => queueMicrotask(saveCheckpoint), true)
    addEventListener('pagehide', saveCheckpoint)
    document.addEventListener('visibilitychange', saveCheckpoint)
    setInterval(saveCheckpoint, 750)
}
