// Some Android WebViews report a zero CSS small viewport during view attachment.
function sizeActivity() {
    if (!innerHeight) return
    for (const node of document.querySelectorAll('html, body, main, .ml-stage')) {
        node.style.setProperty('height', innerHeight + 'px', 'important')
    }
}
sizeActivity()
addEventListener('resize',sizeActivity)

// Let the native tabletop pane offer the current lesson buttons below the hinge.
window.tabletopActions = () => Array.from(document.querySelectorAll('button')).filter(button =>
    button.id && !button.disabled && !button.closest('[inert]') && button.offsetWidth &&
    button.offsetHeight && button.innerText.trim() && getComputedStyle(button).visibility === 'visible'
).map(button => [button.id, button.innerText.trim()]);

if (location.pathname.endsWith('/bee-builder.html')) {
    const small = document.createElement('style')
    small.textContent = `
        main { min-height: 0 !important }
        @media (max-height: 540px) {
            main[data-screen="lesson"] #world { inset: 32px 8% 76px 30% }
            #instruction { font-size: 17px; line-height: 1.15 }
            #controls { bottom: 8px; gap: 6px }
            button.control { min-height: 44px; font-size: 15px; padding: 7px 10px }
        }`
    document.head.append(small)
}
