checkpoint(() => {
    if (stage === 'cover') return null
    saveMode()
    return {stage, mode, sessions:[...sessions]}
}, saved => {
    for (const [id,session] of saved.sessions) sessions.set(id,session)
    if (saved.mode) enterMode(saved.mode)
    else if (saved.stage === 'menu') showMenu()
    else if (saved.stage === 'ecosystems') showEcosystems()
    else {
        startDiscovery()
        if (saved.stage.startsWith('observe-')) observe(saved.stage.slice(8))
        if (saved.stage.startsWith('learn-') || saved.stage === 'discovery-rescue') learnRemove()
    }
})
