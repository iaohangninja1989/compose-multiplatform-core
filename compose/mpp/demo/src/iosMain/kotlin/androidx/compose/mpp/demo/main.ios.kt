// Use `xcodegen` first, then `open ./SkikoSample.xcodeproj` and then Run button in XCode.
package androidx.compose.mpp.demo

import androidx.compose.mpp.demo.bugs.IosBugs
import androidx.compose.mpp.demo.bugs.StartRecompositionCheck
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ExperimentalComposeApi
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExportObjCClass
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toCValues
import platform.Foundation.NSCoder
import platform.Foundation.NSLog
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSelectorFromString
import platform.Foundation.NSStringFromClass
import platform.UIKit.NSLayoutConstraint
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDelegateProtocol
import platform.UIKit.UIApplicationDelegateProtocolMeta
import platform.UIKit.UIApplicationMain
import platform.UIKit.UIButton
import platform.UIKit.UIButtonTypeSystem
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventTouchUpInside
import platform.UIKit.UILabel
import platform.UIKit.UIResponder
import platform.UIKit.UIResponderMeta
import platform.UIKit.UIScreen
import platform.UIKit.UIScene
import platform.UIKit.UISceneConfiguration
import platform.UIKit.UISceneConnectionOptions
import platform.UIKit.UISceneDelegateProtocol
import platform.UIKit.UISceneSession
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.UIWindowSceneDelegateProtocol
import platform.UIKit.addChildViewController
import platform.UIKit.didMoveToParentViewController

/**
 * To run the demo project:
 * - install the latest version of the XCode
 * - in terminal, navigate to the directory "compose/mpp/demo"
 * - run the `./regenerate_xcode_project.sh` command
 * - XCode will open this project automatically
 * - press the Run (Cmd+R) button in the XCode
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main(vararg args: String) {
    androidx.compose.ui.util.enableTraceOSLog()

    val processArgs = NSProcessInfo.processInfo.arguments
        .drop(1)
        .map { it.toString() }
    val launchArgs = args.toList().ifEmpty { processArgs }
    val config = DemoLaunchConfig.fromArgs(launchArgs)
    NSLog("[native-render-route] launchArgs=$launchArgs config=$config")
    NativeBackendDemoAppDelegate.launch("ComposeDemo", config)
}

@Composable
fun IosDemo(
    arg: String,
    makeHostingController: ((Int) -> UIViewController)? = null,
    nativeGraphicsEnabled: Boolean = false,
) {
    val app = remember {
        App(
            extraScreens = listOf(
                IosNativeBackendLauncher,
                IosBugs,
                IosSpecificFeatures,
            ) + listOf(makeHostingController).mapNotNull {
                it?.let {
                    SwiftUIInteropExample(it)
                }
            }
        )
    }
    when (arg) {
        "demo=StartRecompositionCheck" ->
            // The issue tested by this demo can be properly reproduced/tested only right after app
            // start
            StartRecompositionCheck.content()
        NativeBackendLauncherArg ->
            NativeBackendLauncherPage(
                openPage = ::openNativeBackendDemoPage,
                demoCases = NativeBackendDemoCases.map {
                    NativeBackendLaunchCase(
                        id = it.id,
                        label = it.label,
                        group = it.group,
                    )
                },
                openCase = ::openNativeBackendDemoCase,
            )
        "demo=NativeBackendValidation" ->
            NativeBackendValidationPage(nativeHostEnabled = nativeGraphicsEnabled)
        "demo=NativeBackendImageOnly" ->
            NativeBackendImageOnlyPage(nativeHostEnabled = nativeGraphicsEnabled)
        "demo=NativeBackendBasicLayout" ->
            NativeBackendBasicLayoutPage(nativeHostEnabled = nativeGraphicsEnabled)
        "demo=NativeBackendInputFocus" ->
            NativeBackendInputFocusPage(nativeHostEnabled = nativeGraphicsEnabled)
        "demo=NativeBackendScrollHosts" ->
            NativeBackendScrollHostsPage(nativeHostEnabled = nativeGraphicsEnabled)
        "demo=NativeBackendScrollBounce" ->
            NativeBackendScrollBouncePage(nativeHostEnabled = nativeGraphicsEnabled)
        "demo=NativeBackendMaterial" ->
            NativeBackendMaterialPage(nativeHostEnabled = nativeGraphicsEnabled)
        else -> {
            if (arg.startsWith("case=")) {
                val caseId = arg.removePrefix("case=")
                nativeBackendDemoCaseById(caseId)?.content?.invoke() ?: app.Content()
            } else {
                app.Content()
            }
        }
    }
}

internal data class DemoLaunchConfig(
    val arg: String = NativeBackendLauncherArg,
    val nativeGraphicsEnabled: Boolean = false,
    val showLauncherBack: Boolean = false,
) {
    companion object {
        fun fromArgs(args: List<String>): DemoLaunchConfig {
            val nativeGraphicsEnabled = args.any {
                it == "native=1" || it == "nativeonly=1" || it == "nativegraphics=1"
            }
            return DemoLaunchConfig(
                arg = args.firstOrNull { it.startsWith("demo=") || it.startsWith("case=") }
                    ?: NativeBackendLauncherArg,
                nativeGraphicsEnabled = nativeGraphicsEnabled,
                showLauncherBack = args.any { it == "showlauncherback=1" },
            )
        }
    }
}

private const val NativeBackendLauncherArg = "demo=NativeBackendLauncher"

private fun createDemoViewController(config: DemoLaunchConfig): UIViewController =
    if (config.showLauncherBack) {
        NativeBackendDemoContainerViewController(
            title = titleForDemoArg(config.arg),
            contentViewController = createComposeDemoViewController(config),
        )
    } else {
        createComposeDemoViewController(config)
    }

@OptIn(ExperimentalComposeApi::class, ExperimentalComposeUiApi::class)
private fun createComposeDemoViewController(config: DemoLaunchConfig): UIViewController =
    ComposeUIViewController(configure = {
        experimentalNativeGraphicsRendering = config.nativeGraphicsEnabled
    }) {
        IosDemo(
            arg = config.arg,
            nativeGraphicsEnabled = config.nativeGraphicsEnabled,
        )
    }

private fun titleForDemoArg(arg: String): String =
    when (arg) {
        "demo=NativeBackendValidation" -> "Validation"
        "demo=NativeBackendImageOnly" -> "Image Only"
        "demo=NativeBackendBasicLayout" -> "Basic Layout"
        "demo=NativeBackendInputFocus" -> "Input + Focus"
        "demo=NativeBackendScrollHosts" -> "Scroll Hosts"
        "demo=NativeBackendScrollBounce" -> "Scroll Bounce"
        "demo=NativeBackendMaterial" -> "Material Controls"
        else -> {
            if (arg.startsWith("case=")) {
                nativeBackendDemoCaseById(arg.removePrefix("case="))?.label ?: "Demo"
            } else {
                "Demo"
            }
        }
    }

@ExportObjCClass
private class NativeBackendDemoContainerViewController : UIViewController {
    private val pageTitle: String
    private val contentViewController: UIViewController

    constructor(title: String, contentViewController: UIViewController) : super(nibName = null, bundle = null) {
        this.pageTitle = title
        this.contentViewController = contentViewController
    }

    constructor(coder: NSCoder) : super(coder) {
        this.pageTitle = "Demo"
        this.contentViewController = UIViewController()
    }

    override fun viewDidLoad() {
        super.viewDidLoad()

        view.setBackgroundColor(UIColor.whiteColor)

        val topBar = platform.UIKit.UIView()
        topBar.setBackgroundColor(UIColor.whiteColor)
        topBar.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(topBar)

        val button = UIButton.buttonWithType(UIButtonTypeSystem)
        button.setTitle("Back", forState = 0u)
        button.translatesAutoresizingMaskIntoConstraints = false
        button.addTarget(
            target = this,
            action = NSSelectorFromString(::backToLauncher.name),
            forControlEvents = UIControlEventTouchUpInside,
        )
        topBar.addSubview(button)

        val titleLabel = UILabel()
        titleLabel.text = pageTitle
        titleLabel.textAlignment = 1
        titleLabel.font = titleLabel.font.fontWithSize(17.0)
        titleLabel.translatesAutoresizingMaskIntoConstraints = false
        topBar.addSubview(titleLabel)

        addChildViewController(contentViewController)
        contentViewController.view.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(contentViewController.view)
        contentViewController.didMoveToParentViewController(this)

        NSLayoutConstraint.activateConstraints(
            listOf(
                topBar.leftAnchor.constraintEqualToAnchor(view.leftAnchor),
                topBar.rightAnchor.constraintEqualToAnchor(view.rightAnchor),
                topBar.topAnchor.constraintEqualToAnchor(view.safeAreaLayoutGuide.topAnchor),
                topBar.heightAnchor.constraintEqualToConstant(44.0),
                button.leftAnchor.constraintEqualToAnchor(topBar.leftAnchor, constant = 12.0),
                button.centerYAnchor.constraintEqualToAnchor(topBar.centerYAnchor),
                button.widthAnchor.constraintGreaterThanOrEqualToConstant(64.0),
                button.heightAnchor.constraintEqualToConstant(44.0),
                titleLabel.centerXAnchor.constraintEqualToAnchor(topBar.centerXAnchor),
                titleLabel.centerYAnchor.constraintEqualToAnchor(topBar.centerYAnchor),
                titleLabel.leftAnchor.constraintGreaterThanOrEqualToAnchor(button.rightAnchor, constant = 8.0),
                contentViewController.view.leftAnchor.constraintEqualToAnchor(view.leftAnchor),
                contentViewController.view.rightAnchor.constraintEqualToAnchor(view.rightAnchor),
                contentViewController.view.topAnchor.constraintEqualToAnchor(topBar.bottomAnchor),
                contentViewController.view.bottomAnchor.constraintEqualToAnchor(view.bottomAnchor),
            )
        )
    }

    @ObjCAction
    fun backToLauncher() {
        openNativeBackendLauncher()
    }
}

val IosNativeBackendLauncher: Screen = Screen.Example("NativeBackendLauncher") {
    NativeBackendLauncherPage(
        openPage = ::openNativeBackendDemoPage,
        demoCases = NativeBackendDemoCases.map {
            NativeBackendLaunchCase(
                id = it.id,
                label = it.label,
                group = it.group,
            )
        },
        openCase = ::openNativeBackendDemoCase,
    )
}

internal fun openNativeBackendDemoPage(phase: String, nativeOnly: Boolean) {
    NativeBackendDemoAppDelegate.show(
        DemoLaunchConfig(
            arg = "demo=$phase",
            nativeGraphicsEnabled = nativeOnly,
            showLauncherBack = true,
        )
    )
}

internal fun openNativeBackendDemoCase(caseId: String, nativeOnly: Boolean) {
    NativeBackendDemoAppDelegate.show(
        DemoLaunchConfig(
            arg = "case=$caseId",
            nativeGraphicsEnabled = nativeOnly,
            showLauncherBack = true,
        )
    )
}

internal fun openNativeBackendLauncher() {
    NativeBackendDemoAppDelegate.show(DemoLaunchConfig(arg = NativeBackendLauncherArg))
}

private var nativeBackendInitialConfig = DemoLaunchConfig()
private var nativeBackendWindow: UIWindow? = null

internal class NativeBackendDemoAppDelegate : UIResponder, UIApplicationDelegateProtocol {
    companion object Companion : UIResponderMeta(), UIApplicationDelegateProtocolMeta {
        fun launch(executableName: String, config: DemoLaunchConfig) {
            nativeBackendInitialConfig = config
            memScoped {
                val argc = 1
                val argv = arrayOf(executableName).map { it.cstr.ptr }.toCValues()
                autoreleasepool {
                    UIApplicationMain(argc, argv, null, NSStringFromClass(NativeBackendDemoAppDelegate))
                }
            }
        }

        fun show(config: DemoLaunchConfig) {
            val rootViewController = createDemoViewController(config)
            nativeBackendWindow?.rootViewController = rootViewController
            nativeBackendWindow?.makeKeyAndVisible()
        }
    }

    @Suppress("unused")
    @OptIn(BetaInteropApi::class)
    @OverrideInit
    constructor() : super()

    private var delegateWindow: UIWindow? = null

    override fun window() = delegateWindow

    override fun setWindow(window: UIWindow?) {
        delegateWindow = window
        nativeBackendWindow = window
    }

    override fun application(application: UIApplication, didFinishLaunchingWithOptions: Map<Any?, *>?): Boolean {
        window = UIWindow(frame = UIScreen.mainScreen.bounds)
        nativeBackendWindow = window
        Companion.show(nativeBackendInitialConfig)
        return true
    }
}

private lateinit var MakeRootViewController: () -> UIViewController
@OptIn(BetaInteropApi::class)
private fun UIKitMain(makeRootViewController: () -> UIViewController) {
    MakeRootViewController = makeRootViewController
    memScoped {
        val argc = 1
        val argv = arrayOf("ComposeDemo").map { it.cstr.ptr }.toCValues()
        autoreleasepool {
            UIApplicationMain(argc, argv, null, NSStringFromClass(IOSAppDelegate))
        }
    }
}

private class IOSAppDelegate : UIResponder, UIApplicationDelegateProtocol {
    companion object Companion : UIResponderMeta(), UIApplicationDelegateProtocolMeta

    @Suppress("unused")
    @OptIn(BetaInteropApi::class)
    @OverrideInit
    constructor() : super()

    override fun application(
        application: UIApplication,
        didFinishLaunchingWithOptions: Map<Any?, *>?
    ): Boolean = true

    @OptIn(BetaInteropApi::class)
    override fun application(
        application: UIApplication,
        configurationForConnectingSceneSession: UISceneSession,
        options: UISceneConnectionOptions
    ): UISceneConfiguration {
        val config = UISceneConfiguration()
        config.delegateClass = IOSSceneDelegate.`class`()
        config.sceneClass = UIWindowScene.`class`()
        return config
    }
}

private class IOSSceneDelegate: UIResponder, UIWindowSceneDelegateProtocol, UISceneDelegateProtocol {
    companion object Companion : UIResponderMeta(), UIApplicationDelegateProtocolMeta

    @Suppress("unused")
    @OptIn(BetaInteropApi::class)
    @OverrideInit
    constructor() : super()

    private var _window: UIWindow? = null
    override fun window() = _window

    override fun scene(
        scene: UIScene,
        willConnectToSession: UISceneSession,
        options: UISceneConnectionOptions
    ) {
        scene as UIWindowScene
        _window = UIWindow(windowScene = scene)
        _window!!.rootViewController = MakeRootViewController()
        _window!!.makeKeyAndVisible()
    }
}
