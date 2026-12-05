import com.mlmvpn.scanner.engines.mae.registry.ServiceRegistry
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class ServiceRegistrySmokeTest {
    @Test
    fun bundledCatalogueParses() {
        val json = File("../../app/src/main/assets/mae/services.json").readText()
        assertNotNull(ServiceRegistry.parse(json))
    }
}
