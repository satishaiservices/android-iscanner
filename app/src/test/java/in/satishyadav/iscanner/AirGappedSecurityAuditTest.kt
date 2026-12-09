package `in`.satishyadav.iscanner

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AirGappedSecurityAuditTest {

    @Test
    fun `merged manifest declares ONLY CAMERA permission and zero network or broad storage permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_PROVIDERS
        )

        val permissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue("CAMERA permission must be declared", Manifest.permission.CAMERA in permissions)

        val forbiddenPermissions = setOf(
            Manifest.permission.INTERNET,
            Manifest.permission.ACCESS_NETWORK_STATE,
            Manifest.permission.ACCESS_WIFI_STATE,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.MANAGE_EXTERNAL_STORAGE"
        )
        forbiddenPermissions.forEach { forbidden ->
            assertFalse("Forbidden permission found in merged manifest: $forbidden", forbidden in permissions)
        }
        val internalAndroidXPermission = "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        assertEquals(setOf(Manifest.permission.CAMERA), permissions - internalAndroidXPermission)

        // Cross-check the actual merged AndroidManifest.xml intermediate file if present
        val mergedManifest = findMergedManifestFile()
        if (mergedManifest != null) {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(mergedManifest)
            val nodes = doc.getElementsByTagName("uses-permission")
            val xmlPermissions = (0 until nodes.length).mapNotNull { idx ->
                nodes.item(idx).attributes?.getNamedItem("android:name")?.nodeValue
            }.toSet()
            assertFalse(Manifest.permission.INTERNET in xmlPermissions)
            assertFalse(Manifest.permission.ACCESS_NETWORK_STATE in xmlPermissions)
            assertEquals(setOf(Manifest.permission.CAMERA), xmlPermissions - internalAndroidXPermission)
        }
    }

    @Test
    fun `FileProvider is private non-exported and backups are disabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PROVIDERS
        )

        val fileProvider = pkgInfo.providers?.firstOrNull {
            it.authority == "in.satishyadav.iscanner.fileprovider"
        }
        assertNotNull("Private FileProvider in.satishyadav.iscanner.fileprovider must exist", fileProvider)
        assertFalse("FileProvider must not be exported", fileProvider!!.exported)
        assertTrue("FileProvider must grant URI permissions", fileProvider.grantUriPermissions)

        val allowBackup = (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        assertFalse("android:allowBackup must be false", allowBackup)
    }

    @Test
    fun `compiled classes and classpath contain zero network or analytics SDKs`() {
        val bannedSdkClasses = listOf(
            "okhttp3.OkHttpClient",
            "retrofit2.Retrofit",
            "com.android.volley.RequestQueue",
            "io.ktor.client.HttpClient",
            "com.google.firebase.analytics.FirebaseAnalytics",
            "com.google.android.gms.measurement.AppMeasurement",
            "com.appsflyer.AppsFlyerLib",
            "com.facebook.appevents.AppEventsLogger"
        )
        val loader = this::class.java.classLoader!!
        bannedSdkClasses.forEach { className ->
            val loaded = runCatching { Class.forName(className, false, loader) }.isSuccess
            assertFalse("Forbidden network/tracking SDK class present: $className", loaded)
        }

        // Also scan compiled app class names in build/intermediates or build/tmp if present
        val classDirs = listOf(
            File("build/tmp/kotlin-classes/debug"),
            File("build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"),
            File("app/build/tmp/kotlin-classes/debug")
        ).filter { it.exists() }

        classDirs.forEach { dir ->
            dir.walkTopDown()
                .filter { it.isFile && it.extension == "class" }
                .forEach { classFile ->
                    val path = classFile.invariantSeparatorsPath
                    assertFalse("Unexpected OkHttp/Retrofit class in app output: $path", path.contains("okhttp3") || path.contains("retrofit2"))
                }
        }
    }

    private fun findMergedManifestFile(): File? {
        val searchRoots = listOf(File("build/intermediates"), File("app/build/intermediates"))
        return searchRoots
            .filter { it.exists() }
            .flatMap { root -> root.walkTopDown().toList() }
            .firstOrNull { file ->
                file.isFile &&
                    file.name == "AndroidManifest.xml" &&
                    file.invariantSeparatorsPath.contains("merged_manifest") &&
                    file.invariantSeparatorsPath.contains("debug")
            }
    }
}
