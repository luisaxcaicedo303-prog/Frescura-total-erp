package com.frescuratotal.erp.users.service;

import com.frescuratotal.erp.users.dao.UserDAO;
import com.frescuratotal.erp.users.model.User;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PROCESO: Prueba las reglas de usuarios (registro, cambio de rol y
 * activar o desactivar) con datos simulados, sin base de datos.
 *
 * @author LUISA CAICEDO
 */
class UserServiceMockTest {

    private UserDAO userDAO;
    private UserService service;

    @BeforeEach
    void setUp() {
        userDAO = mock(UserDAO.class);
        service = new UserService(userDAO);
    }

    // arma un usuario de prueba con el rol y estado que se pidan
    private User user(int id, String role, boolean active) {
        User user = new User();
        user.setId(id);
        user.setName("Usuario " + id);
        user.setEmail("usuario" + id + "@frescura.com");
        user.setRoleName(role);
        user.setActive(active);
        return user;
    }

    @Test
    void registraEmpleadoConDatosValidos() throws SQLException {
        when(userDAO.emailExists("nuevo@frescura.com")).thenReturn(false);
        when(userDAO.create("Nuevo Empleado", "nuevo@frescura.com", "Clave2026*", 4)).thenReturn(9);

        assertEquals(9, service.createUser(" Nuevo Empleado ", "nuevo@frescura.com", "Clave2026*", 4));
    }

    @Test
    void noRegistraCorreoRepetido() throws SQLException {
        when(userDAO.emailExists("ana@frescura.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.createUser("Ana", "ana@frescura.com", "Clave2026*", 1));

        verify(userDAO, never()).create(anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    void noRegistraDatosMalos() {
        // nombre vacio, correo sin @, clave corta y rol invalido
        assertThrows(IllegalArgumentException.class,
                () -> service.createUser("  ", "a@b.com", "Clave2026*", 1));
        assertThrows(IllegalArgumentException.class,
                () -> service.createUser("Ana", "correo-malo", "Clave2026*", 1));
        assertThrows(IllegalArgumentException.class,
                () -> service.createUser("Ana", "a@b.com", "corta", 1));
        assertThrows(IllegalArgumentException.class,
                () -> service.createUser("Ana", "a@b.com", "Clave2026*", 0));
    }

    @Test
    void noDejaQuitarElRolAlUltimoAdministrador() throws SQLException {
        when(userDAO.findActiveById(1)).thenReturn(user(1, User.ROLE_ADMINISTRATOR, true));
        when(userDAO.findRoleIdByName(User.ROLE_ADMINISTRATOR)).thenReturn(1);
        when(userDAO.countActiveAdministrators()).thenReturn(1);

        assertThrows(IllegalStateException.class, () -> service.changeUserRole(1, 4));

        verify(userDAO, never()).updateRole(anyInt(), anyInt());
    }

    @Test
    void noDejaDesactivarAlUltimoAdministrador() throws SQLException {
        when(userDAO.findAll()).thenReturn(List.of(user(1, User.ROLE_ADMINISTRATOR, true)));
        when(userDAO.countActiveAdministrators()).thenReturn(1);

        assertThrows(IllegalStateException.class, () -> service.updateUserStatus(1, false));

        verify(userDAO, never()).updateStatus(anyInt(), anyBoolean());
    }

    @Test
    void desactivaUnVendedor() throws SQLException {
        when(userDAO.findAll()).thenReturn(List.of(user(6, User.ROLE_SELLER, true)));
        when(userDAO.updateStatus(6, false)).thenReturn(true);

        service.updateUserStatus(6, false);

        verify(userDAO).updateStatus(6, false);
    }

    @Test
    void avisaSiElUsuarioYaEstabaInactivo() throws SQLException {
        when(userDAO.findAll()).thenReturn(List.of(user(6, User.ROLE_SELLER, false)));

        assertThrows(IllegalArgumentException.class, () -> service.updateUserStatus(6, false));
    }
}
