package org.ecotrack_project.service.Implement;

import org.ecotrack_project.dto.request.ProgramacionRequest;
import org.ecotrack_project.entity.DetalleEntity;
import org.ecotrack_project.entity.ProgramacionEntity;
import org.ecotrack_project.entity.SolicitudEntity;
import org.ecotrack_project.entity.UsuarioEntity;
import org.ecotrack_project.entity.VehiculoEntity;
import org.ecotrack_project.enums.EstadoProgramacion;
import org.ecotrack_project.enums.EstadoSolicitud;
import org.ecotrack_project.enums.Rol;
import org.ecotrack_project.enums.TipoVehiculo;
import org.ecotrack_project.repository.*;
import org.ecotrack_project.security.UsuarioDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.DayOfWeek;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgramacionServiceImplTest {

    @Mock
    private ProgramacionRepository programacionRepository;
    @Mock
    private SolicitudRepository solicitudRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private RecomendacionRepository recomendacionRepository;
    @Mock
    private NotificacionRepository notificacionRepository;
    @Mock
    private DetalleRepository detalleRepository;
    @Mock
    private VehiculoRepository vehiculoRepository;
    @Mock
    private ColaRepository colaRepository;
    @Mock
    private LiberacionRecursosService liberacionRecursosService;
    @Mock
    private CargaRepository cargaRepository;
    @Mock
    private FinalizacionProgramacionService finalizacionProgramacionService;
    @Mock
    private Clock clock;

    @InjectMocks
    private ProgramacionServiceImpl service;

    @AfterEach
    void limpiarContextoDeSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registrarProgramacionAsignaJefeActualizaSolicitudYNotifica() {
        UsuarioEntity coordinador = UsuarioEntity.builder()
                .idUsuario(9)
                .username("coord")
                .rol(Rol.COORDINADOR)
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new UsuarioDetails(coordinador), null, List.of())
        );
        SolicitudEntity solicitud = SolicitudEntity.builder()
                .idSolicitud(4)
                .estado(EstadoSolicitud.PAGO_TOTAL_CONFIRMADO)
                .build();
        UsuarioEntity jefe = UsuarioEntity.builder()
                .idUsuario(12)
                .rol(Rol.JEFE_UNIDAD)
                .build();
        LocalDate fecha = LocalDate.now(ZoneId.of("America/Lima"))
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        when(solicitudRepository.findByIdForUpdate(4)).thenReturn(Optional.of(solicitud));
        when(programacionRepository.existsBySolicitud_IdSolicitud(4)).thenReturn(false);
        when(usuarioRepository.findByRolAndEstadoTrue(Rol.JEFE_UNIDAD)).thenReturn(List.of(jefe));
        when(programacionRepository.findFirstByJefeUnidad_IdUsuarioOrderByFechaRegistroDescIdProgramacionDesc(12))
                .thenReturn(Optional.empty());
        when(programacionRepository.save(any(ProgramacionEntity.class))).thenAnswer(invocation -> {
            ProgramacionEntity programacion = invocation.getArgument(0);
            programacion.setIdProgramacion(18);
            return programacion;
        });
        ProgramacionRequest request = ProgramacionRequest.builder()
                .idSolicitud(4)
                .fechaEjecucion(fecha)
                .build();

        var response = service.registrarProgramacion(request);

        ArgumentCaptor<ProgramacionEntity> captor = ArgumentCaptor.forClass(ProgramacionEntity.class);
        verify(programacionRepository).save(captor.capture());
        assertTrue(response.isSuccess());
        assertEquals(18, response.getData());
        assertEquals(jefe, captor.getValue().getJefeUnidad());
        assertEquals(EstadoProgramacion.ASIGNADO, captor.getValue().getEstado());
        assertEquals(EstadoSolicitud.PROGRAMADO, solicitud.getEstado());
        verify(notificacionRepository, org.mockito.Mockito.times(2)).save(any());
    }

    @Test
    void registrarProgramacionRechazaFechaDeFinDeSemanaSinConsultarRepositorios() {
        ProgramacionRequest request = ProgramacionRequest.builder()
                .idSolicitud(4)
                .fechaEjecucion(LocalDate.now(ZoneId.of("America/Lima"))
                        .with(TemporalAdjusters.next(DayOfWeek.SATURDAY)))
                .build();

        var response = service.registrarProgramacion(request);

        assertFalse(response.isSuccess());
        assertEquals(
                "La fecha de ejecución debe corresponder a un día laborable de lunes a viernes",
                response.getMessage()
        );
        verify(solicitudRepository, never()).findByIdForUpdate(anyInt());
    }

    @Test
    void registrarProgramacionRechazaFechaAnteriorAMananaSinConsultarRepositorios() {
        LocalDate fechaAnterior = LocalDate.now(ZoneId.of("America/Lima")).minusDays(1);
        while (fechaAnterior.getDayOfWeek() == DayOfWeek.SATURDAY
                || fechaAnterior.getDayOfWeek() == DayOfWeek.SUNDAY) {
            fechaAnterior = fechaAnterior.minusDays(1);
        }
        ProgramacionRequest request = ProgramacionRequest.builder()
                .idSolicitud(4)
                .fechaEjecucion(fechaAnterior)
                .build();

        var response = service.registrarProgramacion(request);

        assertFalse(response.isSuccess());
        assertEquals(
                "La fecha de ejecución debe ser como mínimo el día siguiente a la fecha actual",
                response.getMessage()
        );
        verify(solicitudRepository, never()).findByIdForUpdate(anyInt());
    }

    @Test
    void ejecutarProgramacionActualizaLaSolicitudAEnEjecucion() {
        autenticarAdministrador();
        when(clock.instant()).thenReturn(Instant.parse("2026-12-14T16:00:00Z"));
        when(clock.getZone()).thenReturn(ZoneId.of("America/Lima"));
        SolicitudEntity solicitud = SolicitudEntity.builder()
                .idSolicitud(25)
                .estado(EstadoSolicitud.PROGRAMADO)
                .build();
        ProgramacionEntity programacion = ProgramacionEntity.builder()
                .idProgramacion(18)
                .estado(EstadoProgramacion.ASIGNADO)
                .fechaEjecucion(LocalDate.of(2026, 12, 14).atStartOfDay())
                .solicitud(solicitud)
                .build();
        UsuarioEntity transportista = UsuarioEntity.builder()
                .idUsuario(31)
                .build();
        DetalleEntity detalle = DetalleEntity.builder()
                .transportista(transportista)
                .vehiculo(VehiculoEntity.builder()
                        .tipo(TipoVehiculo.VOLQUETE)
                        .build())
                .build();
        when(programacionRepository.findByIdForUpdate(18))
                .thenReturn(Optional.of(programacion));
        when(detalleRepository.findByProgramacion_IdProgramacionAndEstadoTrueOrderByIdDetalleAsc(18))
                .thenReturn(List.of(detalle));

        var response = service.ejecutarProgramacion(18);

        assertTrue(response.isSuccess());
        assertEquals(EstadoProgramacion.EJECUTANDO, programacion.getEstado());
        assertEquals(EstadoSolicitud.EJECUTANDO, solicitud.getEstado());
        verify(solicitudRepository).save(solicitud);
    }

    @Test
    void ejecutarProgramacionRechazaEjecucionEnFinDeSemana() {
        autenticarAdministrador();
        when(clock.instant()).thenReturn(Instant.parse("2026-12-12T16:00:00Z"));
        when(clock.getZone()).thenReturn(ZoneId.of("America/Lima"));
        when(programacionRepository.findByIdForUpdate(18)).thenReturn(Optional.of(
                ProgramacionEntity.builder()
                        .idProgramacion(18)
                        .estado(EstadoProgramacion.ASIGNADO)
                        .fechaEjecucion(LocalDate.of(2026, 12, 11).atStartOfDay())
                        .build()
        ));

        var response = service.ejecutarProgramacion(18);

        assertFalse(response.isSuccess());
        assertEquals(
                "La programación solo se puede ejecutar en días laborables de lunes a viernes",
                response.getMessage()
        );
        verify(detalleRepository, never())
                .findByProgramacion_IdProgramacionAndEstadoTrueOrderByIdDetalleAsc(18);
    }

    @Test
    void ejecutarProgramacionRequiereUnVolquete() {
        autenticarAdministrador();
        when(clock.instant()).thenReturn(Instant.parse("2026-12-14T16:00:00Z"));
        when(clock.getZone()).thenReturn(ZoneId.of("America/Lima"));
        when(programacionRepository.findByIdForUpdate(18)).thenReturn(Optional.of(
                ProgramacionEntity.builder()
                        .idProgramacion(18)
                        .estado(EstadoProgramacion.ASIGNADO)
                        .fechaEjecucion(LocalDate.of(2026, 12, 14).atStartOfDay())
                        .build()
        ));
        when(detalleRepository.findByProgramacion_IdProgramacionAndEstadoTrueOrderByIdDetalleAsc(18))
                .thenReturn(List.of(DetalleEntity.builder()
                        .vehiculo(VehiculoEntity.builder().tipo(TipoVehiculo.EXCAVADORA).build())
                        .build()));

        var response = service.ejecutarProgramacion(18);

        assertFalse(response.isSuccess());
        assertEquals(
                "Debe asignar al menos un volquete antes de ejecutar la programación",
                response.getMessage()
        );
        verify(programacionRepository, never()).save(any(ProgramacionEntity.class));
    }

    private void autenticarAdministrador() {
        UsuarioEntity administrador = UsuarioEntity.builder()
                .idUsuario(1)
                .rol(Rol.ADMINISTRADOR)
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new UsuarioDetails(administrador), null, List.of()
                )
        );
    }
}
