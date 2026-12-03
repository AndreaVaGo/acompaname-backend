package dev.andrea.acompaname_backend.user;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorEntity;
import dev.andrea.acompaname_backend.caregiverprofile.PerfilCuidadorRepository;
import dev.andrea.acompaname_backend.chat.MensajeRepository;
import dev.andrea.acompaname_backend.fichaje.FichajeRepository;
import dev.andrea.acompaname_backend.payment.PagoRepository;
import dev.andrea.acompaname_backend.review.ValoracionEntity;
import dev.andrea.acompaname_backend.review.ValoracionRepository;
import dev.andrea.acompaname_backend.schedule.BloqueOcupadoRepository;
import dev.andrea.acompaname_backend.schedule.SuscripcionCalendarioRepository;
import dev.andrea.acompaname_backend.servicerequest.SolicitudEntity;
import dev.andrea.acompaname_backend.servicerequest.SolicitudRepository;
import dev.andrea.acompaname_backend.suggestion.SugerenciaRepository;
import dev.andrea.acompaname_backend.user.dtos.MisDatosDTO;
import dev.andrea.acompaname_backend.verificacion.VerificacionRepository;

// Reúne todo lo que la aplicación guarda de una persona (ACOM-267). Es el reverso de AnonimizadorDeCuenta:
// allí se borra lo personal, aquí se entrega. Si se guarda un dato personal nuevo, hay que añadirlo en los dos
@Component
public class ExportadorDeDatos {

    static final String ROL_FAMILIA = "FAMILIA";
    static final String ROL_CUIDADOR = "CUIDADOR";

    private final PerfilCuidadorRepository perfilCuidadorRepository;
    private final SolicitudRepository solicitudRepository;
    private final ValoracionRepository valoracionRepository;
    private final PagoRepository pagoRepository;
    private final FichajeRepository fichajeRepository;
    private final MensajeRepository mensajeRepository;
    private final SugerenciaRepository sugerenciaRepository;
    private final VerificacionRepository verificacionRepository;
    private final BloqueOcupadoRepository bloqueOcupadoRepository;
    private final SuscripcionCalendarioRepository suscripcionCalendarioRepository;

    public ExportadorDeDatos(PerfilCuidadorRepository perfilCuidadorRepository,
            SolicitudRepository solicitudRepository, ValoracionRepository valoracionRepository,
            PagoRepository pagoRepository, FichajeRepository fichajeRepository,
            MensajeRepository mensajeRepository, SugerenciaRepository sugerenciaRepository,
            VerificacionRepository verificacionRepository, BloqueOcupadoRepository bloqueOcupadoRepository,
            SuscripcionCalendarioRepository suscripcionCalendarioRepository) {
        this.perfilCuidadorRepository = perfilCuidadorRepository;
        this.solicitudRepository = solicitudRepository;
        this.valoracionRepository = valoracionRepository;
        this.pagoRepository = pagoRepository;
        this.fichajeRepository = fichajeRepository;
        this.mensajeRepository = mensajeRepository;
        this.sugerenciaRepository = sugerenciaRepository;
        this.verificacionRepository = verificacionRepository;
        this.bloqueOcupadoRepository = bloqueOcupadoRepository;
        this.suscripcionCalendarioRepository = suscripcionCalendarioRepository;
    }

    @Transactional(readOnly = true)
    public MisDatosDTO exportar(UsuarioEntity usuario) {
        String email = usuario.getEmail();

        MisDatosDTO.Cuenta cuenta = new MisDatosDTO.Cuenta(usuario.getId(), usuario.getNombre(), email,
                usuario.getTelefono(),
                usuario.getRoles().stream().map(rol -> rol.getName()).sorted().toList(),
                usuario.isActivo(), usuario.isDosPasos(), usuario.getFechaAlta());

        MisDatosDTO.PerfilCuidador perfil = perfilCuidadorRepository.findByUsuarioEmail(email)
                .map(this::aPerfil)
                .orElse(null);

        List<MisDatosDTO.Solicitud> solicitudes = new ArrayList<>();
        for (SolicitudEntity solicitud : solicitudRepository.findByParticipante(email)) {
            solicitudes.add(aSolicitud(solicitud, email));
        }

        List<MisDatosDTO.Valoracion> valoraciones = new ArrayList<>();
        for (ValoracionEntity v : valoracionRepository.findBySolicitudFamiliaEmail(email)) {
            valoraciones.add(aValoracion(v, ROL_FAMILIA));
        }
        for (ValoracionEntity v : valoracionRepository.findBySolicitudCuidadorUsuarioEmail(email)) {
            valoraciones.add(aValoracion(v, ROL_CUIDADOR));
        }

        List<MisDatosDTO.Pago> pagos = pagoRepository.findByParticipante(email).stream()
                .map(p -> new MisDatosDTO.Pago(p.getSolicitud().getId(), p.getImporte(), nombre(p.getEstado()),
                        p.getFecha()))
                .toList();

        List<MisDatosDTO.Mensaje> mensajes = mensajeRepository.findByEmisorIdOrderByIdAsc(usuario.getId()).stream()
                .map(m -> new MisDatosDTO.Mensaje(m.getSolicitud().getId(), m.getTexto(), m.getFecha()))
                .toList();

        List<MisDatosDTO.Sugerencia> sugerencias = sugerenciaRepository
                .findByUsuarioIdOrderByFechaAscIdAsc(usuario.getId()).stream()
                .map(s -> new MisDatosDTO.Sugerencia(s.getTexto(), s.getFecha()))
                .toList();

        return new MisDatosDTO(LocalDateTime.now(), cuenta, perfil, solicitudes, valoraciones, pagos, mensajes,
                sugerencias);
    }

    private MisDatosDTO.PerfilCuidador aPerfil(PerfilCuidadorEntity perfil) {
        List<MisDatosDTO.Verificacion> verificaciones = verificacionRepository.findByCuidadorId(perfil.getId())
                .stream()
                .map(v -> new MisDatosDTO.Verificacion(nombre(v.getTipo()), nombre(v.getEstado()),
                        v.getReferencia(), v.getSolicitadaEn(), v.getRevisadaEn(), v.getMotivoRechazo()))
                .toList();
        List<MisDatosDTO.BloqueOcupado> bloques = bloqueOcupadoRepository
                .findByCuidadorIdOrderByFechaAscHoraInicioAsc(perfil.getId()).stream()
                .map(b -> new MisDatosDTO.BloqueOcupado(b.getFecha(), b.getHoraInicio(), b.getHoraFin(),
                        b.getMotivo()))
                .toList();
        // Solo se dice SI hay un calendario vinculado: su dirección es un secreto y no sale nunca
        boolean calendario = suscripcionCalendarioRepository.findByCuidadorId(perfil.getId()).isPresent();
        boolean tieneFoto = perfil.getFoto() != null && !perfil.getFoto().isBlank();

        return new MisDatosDTO.PerfilCuidador(perfil.getEspecialidad(), perfil.getAnosExperiencia(),
                perfil.getTarifaHora(), perfil.getBio(), perfil.isTieneVehiculo(), perfil.isDisponibleAhora(),
                perfil.getTipoCuidado(), perfil.getServicios(), perfil.getSexo(), perfil.getCiudad(),
                perfil.getGruposEdad(), perfil.getTitulaciones(), perfil.getOtrasTitulaciones(),
                perfil.getRecargoPersonaExtra(), tieneFoto, calendario, verificaciones, bloques);
    }

    private MisDatosDTO.Solicitud aSolicitud(SolicitudEntity s, String email) {
        boolean esFamilia = s.getFamilia() != null && email.equals(s.getFamilia().getEmail());
        List<MisDatosDTO.Fichaje> fichajes = fichajeRepository.findBySolicitudIdOrderByMomentoAsc(s.getId())
                .stream()
                .map(f -> new MisDatosDTO.Fichaje(nombre(f.getTipo()), f.getMomento(), nombre(f.getUbicacion())))
                .toList();

        // Si es cuidadora, el paciente y su dirección son datos de la familia: no se incluyen
        List<MisDatosDTO.Persona> personas = List.of();
        if (esFamilia && s.getPersonas() != null) {
            personas = s.getPersonas().stream()
                    .map(p -> new MisDatosDTO.Persona(p.getNombre(), p.getEdad(), nombre(p.getGrupoEdad())))
                    .toList();
        }
        return new MisDatosDTO.Solicitud(s.getId(), esFamilia ? ROL_FAMILIA : ROL_CUIDADOR, s.getTipoCuidado(),
                nombre(s.getEstado()), s.getFechaCuidado(), s.getFechaFin(), s.getHoraInicio(), s.getHoraFin(),
                s.getFechaCreacion(), s.getFechaAceptacion(),
                esFamilia ? s.getNombrePaciente() : null, esFamilia ? s.getEdadPaciente() : null,
                esFamilia ? s.getDireccion() : null, esFamilia ? s.getNotas() : null,
                esFamilia ? s.getNecesidades() : null, personas, fichajes,
                esFamilia ? s.getFechaConsentimiento() : null, esFamilia ? s.getVersionConsentimiento() : null);
    }

    private MisDatosDTO.Valoracion aValoracion(ValoracionEntity v, String rol) {
        return new MisDatosDTO.Valoracion(v.getSolicitud().getId(), rol, v.getPuntuacion(), v.getComentario(),
                v.getFecha());
    }

    // Los valores de los enum salen como texto; si falta alguno, null
    private static String nombre(Enum<?> valor) {
        return Optional.ofNullable(valor).map(Enum::name).orElse(null);
    }
}
