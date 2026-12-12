package id.dinzid.hutaorunner.runtime

object NodeBridge {
    init {
        System.loadLibrary("node")
        System.loadLibrary("hutaonode")
    }

    external fun setEnv(key: String, value: String)
    external fun startNodeWithArguments(arguments: Array<String>): Int
}
