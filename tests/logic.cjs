// CI only. Keep the pinned release separate from the native Android sources.
const run=(...args)=>require("node:child_process").execFileSync(args[0],args.slice(1),{stdio:"inherit"})
const sha="cf81ee4c92aba516028968488305a49a50a8462b"
run("git","fetch","--depth=1","origin",sha)
run("git","worktree","add","--detach","../previous",sha)
run("gradle","-p","../previous","assembleDebug","--console=plain")
const native="c9c5d206b382dad6460cf21f7b0353ed0562b042"
run("git","fetch","--depth=1","origin",native)
run("git","worktree","add","--detach","../native121",native)
run("gradle","-p","../native121","assembleDebug","--console=plain")
