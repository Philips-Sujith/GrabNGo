package com.grabngo;

import com.grabngo.repository.AdminRepository;
import com.grabngo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.canteen.seed-demo-data=false",
        "app.canteen.seed-realistic-demo=false",
        "app.canteen.seed-default-admins=false",
        "app.canteen.bootstrap-admin.id=PROD-ADM-01",
        "app.canteen.bootstrap-admin.name=Production Manager",
        "app.canteen.bootstrap-admin.password=ProdBootstrapPass!2026"
})
@Transactional
class ProductionBootstrapTest {

    @Autowired private AdminRepository adminRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void productionFlagsSkipDefaultAdminsAndDemoStudentsAndAllowEnvBootstrapAdmin() {
        assertFalse(adminRepository.existsByAdminUniqueId("ADM-001"),
                "Default hardcoded ADM-001 must not be seeded when seed-default-admins=false");
        assertFalse(adminRepository.existsByAdminUniqueId("ADM-002"),
                "Default hardcoded ADM-002 must not be seeded when seed-default-admins=false");
        assertFalse(userRepository.existsByRegistrationNumberIgnoreCase("2024CS0104"),
                "Demo students must not be seeded when seed-demo-data=false");

        var bootstrapAdmin = adminRepository.findByAdminUniqueIdAndActiveTrue("PROD-ADM-01").orElseThrow();
        assertEquals("Production Manager", bootstrapAdmin.getName());
        assertTrue(passwordEncoder.matches("ProdBootstrapPass!2026", bootstrapAdmin.getPasswordHash()));
    }
}
