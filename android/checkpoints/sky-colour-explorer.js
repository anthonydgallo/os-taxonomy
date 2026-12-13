checkpoint(() => opening.isOpen ? null : state, saved => {
    document.getElementById('opening-start').click()
    Object.assign(state,saved)
    setAngle(saved.angle)
    renderUI()
})
