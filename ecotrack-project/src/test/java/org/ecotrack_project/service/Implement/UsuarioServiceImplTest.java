package org.ecotrack_project.service.Implement;

import org.ecotrack_project.dto.request.LoginRequest;
import org.ecotrack_project.dto.request.SuperUsuarioRequest;
import org.ecotrack_project.dto.request.UsuarioRequest;
import org.ecotrack_project.dto.response.ApiResponse;
import org.ecotrack_project.entity.UsuarioEntity;
import org.ecotrack_project.enums.Rol;
import org.ecotrack_project.enums.SituacionUsuario;
import org.ecotrack_project.initialize.Initialize;
import org.ecotrack_project.repository.UsuarioRepository;
import org.ecotrack_project.security.JwtService;
import org.ecotrack_project.security.UsuarioDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    @Test
    void obtenerTotalPaginasCuentaCoincidenciasDeTodaLaBusquedaDeEmpleados() {
        Initialize.TAMANIO_PAGINA = 7;
        var pageable = PageRequest.of(0, Initialize.TAMANIO_PAGINA);
        when(usuarioRepository.buscarEmpleados("712", Rol.USUARIO, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 1));

        var response = usuarioService.obtenerTotalPaginas("712");

        assertTrue(response.isSuccess());
        assertEquals(1, response.getData());
        verify(usuarioRepository).buscarEmpleados("712", Rol.USUARIO, pageable);
    }

    @Test
    void registrarCuentaGuardaUsuarioConPasswordEncriptadaYRolDeUsuario() {
        UsuarioRequest request = UsuarioRequest.builder()
                .nombre("Ana")
                .apellido("Perez")
                .dni("12345678")
                .correo("ana@example.com")
                .celular("987654321")
                .username("ana.perez")
                .password("ClaveSegura123")
                .build();

        when(usuarioRepository.existsByUsername(request.getUsername())).thenReturn(false);
        when(usuarioRepository.existsByCorreo(request.getCorreo())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("hash-seguro");
        when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(invocation -> {
            UsuarioEntity usuario = invocation.getArgument(0);
            usuario.setIdUsuario(42);
            return usuario;
        });

        ApiResponse<Integer> response = usuarioService.registrarCuenta(request);

        ArgumentCaptor<UsuarioEntity> usuarioCaptor = ArgumentCaptor.forClass(UsuarioEntity.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        UsuarioEntity usuarioGuardado = usuarioCaptor.getValue();

        assertTrue(response.isSuccess());
        assertEquals(42, response.getData());
        assertEquals("hash-seguro", usuarioGuardado.getPassword());
        assertEquals("ana.perez", usuarioGuardado.getUsername());
        assertEquals(Rol.USUARIO, usuarioGuardado.getRol());
        assertEquals(SituacionUsuario.NINGUNO, usuarioGuardado.getSituacion());
        assertTrue(usuarioGuardado.isEstado());
        verify(passwordEncoder).encode("ClaveSegura123");
    }

    @Test
    void registrarCuentaRechazaUsernameDuplicado() {
        UsuarioRequest request = UsuarioRequest.builder()
                .username("ana.perez")
                .correo("ana@example.com")
                .password("ClaveSegura123")
                .build();
        when(usuarioRepository.existsByUsername(request.getUsername())).thenReturn(true);

        ApiResponse<Integer> response = usuarioService.registrarCuenta(request);

        assertFalse(response.isSuccess());
        assertEquals("El username ya está registrado - Digite otro", response.getMessage());
        assertNull(response.getData());
        verify(usuarioRepository, never()).existsByCorreo(any());
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registrarCuentaRechazaCorreoDuplicado() {
        UsuarioRequest request = UsuarioRequest.builder()
                .username("ana.perez")
                .correo("ana@example.com")
                .password("ClaveSegura123")
                .build();
        when(usuarioRepository.existsByUsername(request.getUsername())).thenReturn(false);
        when(usuarioRepository.existsByCorreo(request.getCorreo())).thenReturn(true);

        ApiResponse<Integer> response = usuarioService.registrarCuenta(request);

        assertFalse(response.isSuccess());
        assertEquals("El correo ya está registrado - Digite otro", response.getMessage());
        assertNull(response.getData());
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registrarCuentaRechazaDniDuplicado() {
        UsuarioRequest request = UsuarioRequest.builder()
                .username("ana.perez")
                .correo("ana@example.com")
                .dni("12345678")
                .password("ClaveSegura123")
                .build();
        when(usuarioRepository.existsByUsername(request.getUsername())).thenReturn(false);
        when(usuarioRepository.existsByCorreo(request.getCorreo())).thenReturn(false);
        when(usuarioRepository.existsByDni(request.getDni())).thenReturn(true);

        ApiResponse<Integer> response = usuarioService.registrarCuenta(request);

        assertFalse(response.isSuccess());
        assertEquals("El DNI ya está registrado - Digite otro", response.getMessage());
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void crearSuperUsuarioRechazaDniDuplicado() {
        SuperUsuarioRequest request = crearSolicitudSuperUsuario();
        when(usuarioRepository.existsByUsername(request.getUsername())).thenReturn(false);
        when(usuarioRepository.existsByCorreo(request.getCorreo())).thenReturn(false);
        when(usuarioRepository.existsByDni(request.getDni())).thenReturn(true);

        ApiResponse<Integer> response = usuarioService.crearSuperUsuario(request);

        assertFalse(response.isSuccess());
        assertEquals("El DNI ya está registrado", response.getMessage());
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
    }

    @Test
    void crearSuperUsuarioRechazaPasswordVacia() {
        SuperUsuarioRequest request = crearSolicitudSuperUsuario();
        request.setPassword("");

        ApiResponse<Integer> response = usuarioService.crearSuperUsuario(request);

        assertFalse(response.isSuccess());
        assertEquals(
                "La contraseña debe tener entre 8 y 100 caracteres",
                response.getMessage()
        );
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void actualizarSuperUsuarioRechazaCorreoDeOtroUsuario() {
        SuperUsuarioRequest request = crearSolicitudSuperUsuario();
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(
                UsuarioEntity.builder().idUsuario(7).build()
        ));
        when(usuarioRepository.existsByUsernameAndIdUsuarioNot(request.getUsername(), 7))
                .thenReturn(false);
        when(usuarioRepository.existsByCorreoAndIdUsuarioNot(request.getCorreo(), 7))
                .thenReturn(true);

        ApiResponse<Integer> response = usuarioService.actualizarSuperUsuario(7, request);

        assertFalse(response.isSuccess());
        assertEquals("El correo ya está registrado", response.getMessage());
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
    }

    @Test
    void actualizarSuperUsuarioRechazaDniDeOtroUsuario() {
        SuperUsuarioRequest request = crearSolicitudSuperUsuario();
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(
                UsuarioEntity.builder().idUsuario(7).build()
        ));
        when(usuarioRepository.existsByUsernameAndIdUsuarioNot(request.getUsername(), 7))
                .thenReturn(false);
        when(usuarioRepository.existsByCorreoAndIdUsuarioNot(request.getCorreo(), 7))
                .thenReturn(false);
        when(usuarioRepository.existsByDniAndIdUsuarioNot(request.getDni(), 7))
                .thenReturn(true);

        ApiResponse<Integer> response = usuarioService.actualizarSuperUsuario(7, request);

        assertFalse(response.isSuccess());
        assertEquals("El DNI ya está registrado", response.getMessage());
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
    }

    @Test
    void actualizarSuperUsuarioConservaPasswordSiSeEnviaVacia() {
        SuperUsuarioRequest request = crearSolicitudSuperUsuario();
        request.setPassword("");
        UsuarioEntity usuario = UsuarioEntity.builder()
                .idUsuario(7)
                .password("hash-actual")
                .rol(Rol.COORDINADOR)
                .build();
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.existsByUsernameAndIdUsuarioNot(request.getUsername(), 7))
                .thenReturn(false);
        when(usuarioRepository.existsByCorreoAndIdUsuarioNot(request.getCorreo(), 7))
                .thenReturn(false);
        when(usuarioRepository.existsByDniAndIdUsuarioNot(request.getDni(), 7))
                .thenReturn(false);

        ApiResponse<Integer> response = usuarioService.actualizarSuperUsuario(7, request);

        assertTrue(response.isSuccess());
        assertEquals("hash-actual", usuario.getPassword());
        verify(passwordEncoder, never()).encode(any());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void actualizarSuperUsuarioNoPermiteCambiarElRolDeUnAdministrador() {
        SuperUsuarioRequest request = crearSolicitudSuperUsuario();
        UsuarioEntity administrador = UsuarioEntity.builder()
                .idUsuario(7)
                .rol(Rol.ADMINISTRADOR)
                .build();
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(administrador));

        ApiResponse<Integer> response =
                usuarioService.actualizarSuperUsuario(7, request);

        assertFalse(response.isSuccess());
        assertEquals(
                "No se puede cambiar el rol de una cuenta administradora.",
                response.getMessage()
        );
        assertEquals(Rol.ADMINISTRADOR, administrador.getRol());
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
    }

    @Test
    void cambiarEstadoUsuarioRechazaDesactivarAdministrador() {
        UsuarioEntity administrador = UsuarioEntity.builder()
                .idUsuario(7)
                .rol(Rol.ADMINISTRADOR)
                .estado(true)
                .build();
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(administrador));

        ApiResponse<String> response =
                usuarioService.cambiarEstadoUsuario(7, false);

        assertFalse(response.isSuccess());
        assertEquals(
                "No se puede desactivar una cuenta con rol Administrador.",
                response.getMessage()
        );
        assertTrue(administrador.isEstado());
        verify(usuarioRepository, never()).save(any(UsuarioEntity.class));
    }

    @Test
    void cambiarEstadoUsuarioPermiteReactivarAdministrador() {
        UsuarioEntity administrador = UsuarioEntity.builder()
                .idUsuario(7)
                .rol(Rol.ADMINISTRADOR)
                .estado(false)
                .build();
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(administrador));

        ApiResponse<String> response =
                usuarioService.cambiarEstadoUsuario(7, true);

        assertTrue(response.isSuccess());
        assertTrue(administrador.isEstado());
        verify(usuarioRepository).save(administrador);
    }

    @Test
    void obtenerTokenAutenticaCredencialesYDevuelveJwt() {
        LoginRequest request = LoginRequest.builder()
                .username("ana.perez")
                .password("ClaveSegura123")
                .build();
        UsuarioEntity usuario = UsuarioEntity.builder()
                .idUsuario(42)
                .username(request.getUsername())
                .password("hash-seguro")
                .rol(Rol.USUARIO)
                .estado(true)
                .build();
        UsuarioDetails usuarioDetails = new UsuarioDetails(usuario);
        Authentication authentication = org.mockito.Mockito.mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(usuarioDetails);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(jwtService.generarToken(usuarioDetails)).thenReturn("jwt-de-prueba");

        ApiResponse<String> response = usuarioService.obtenerToken(request);

        assertTrue(response.isSuccess());
        assertEquals("jwt-de-prueba", response.getData());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtService).generarToken(usuarioDetails);
    }

    @Test
    void obtenerTokenRechazaCredencialesInvalidas() {
        LoginRequest request = LoginRequest.builder()
                .username("ana.perez")
                .password("incorrecta")
                .build();
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Credenciales inválidas"));

        ApiResponse<String> response = usuarioService.obtenerToken(request);

        assertFalse(response.isSuccess());
        assertEquals("Username o password incorrectos, o usuario inactivo", response.getMessage());
        assertNull(response.getData());
        verify(jwtService, never()).generarToken(any());
    }

    private SuperUsuarioRequest crearSolicitudSuperUsuario() {
        return SuperUsuarioRequest.builder()
                .nombre("Ana")
                .apellido("Perez")
                .correo("ana@example.com")
                .celular("987654321")
                .username("ana.perez")
                .password("ClaveSegura123")
                .dni("12345678")
                .rol(Rol.COORDINADOR)
                .build();
    }
}
