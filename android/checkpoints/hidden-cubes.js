checkpoint(() => opening.isOpen ? null : {...state, filled:[...state.filled]}, saved => {
    document.getElementById('opening-start').click()
    for (const position of saved.filled) fillAt(...position.split(',').map(Number))
    if (saved.mode === 'fill') return
    stack()
    if (saved.layers >= 3) stack()
    if (saved.mode === 'stack') return
    discover()
    if (saved.mode === 'predict') return
    showCentre()
    if (saved.mode === 'centre') return
    centreCount()
    if (saved.mode === 'explain') return
    Object.assign(state,saved,{filled:new Set(saved.filled)})
    if (saved.mode.startsWith('extension')) extension()
    else if (saved.mode === 'finish') finish()
    else beginCheck()
})
