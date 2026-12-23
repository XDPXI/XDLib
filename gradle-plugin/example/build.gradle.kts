plugins {
    id("dev.xdpxi.xdlib-mod")
}

version = "1.0.0"

xdlibMod {
    modId = "mymod"
    modName = "My Mod"
    modDescription = "Example mod for the XDLib Gradle plugin."
    authors = listOf("Example")
    license = "MIT"
    entrypoint = "com.example.MyMod"
    clientEntrypoint = "com.example.MyModClient"

    targets {
        all()
    }
}
