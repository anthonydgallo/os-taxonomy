checkpoint(() => state.stage === 'cover' ? null : {...state, seen:[...state.seen]}, saved => {
    enterExperience()
    state = {...saved, seen:new Set(saved.seen), animating:false}
    const display = {pack:showPack, compare:showCompare, extension:showTriangles,
        share:showShare, check1:showCheck, check2:showCheck, finish:showFinish}
    display[state.stage]()
})
