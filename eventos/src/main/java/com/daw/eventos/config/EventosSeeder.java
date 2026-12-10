package com.daw.eventos.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.model.Lugar;
import com.daw.eventos.model.Organizador;

import com.daw.eventos.repository.EventoRepository;
import com.daw.eventos.repository.LugarRepository;
import com.daw.eventos.repository.OrganizadorRepository;

import lombok.RequiredArgsConstructor;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class EventosSeeder implements CommandLineRunner {

    private final LugarRepository lugarRepository;
    private final OrganizadorRepository organizadorRepository;
    private final EventoRepository eventoRepository;

    @Override
    @Transactional
    public void run(String... args) {

        crearLugares();
        crearOrganizadores();
        crearEventos();

        System.out.println("Datos de prueba de eventos preparados");
    }

    private void crearLugares() {

        String[][] datos = {
            {"Plaza de España", "Plaza de España", "Sevilla", "Sevilla", "41013", "37.3772", "-5.9869"},
            {"Parque de María Luisa", "Paseo de las Delicias", "Sevilla", "Sevilla", "41013", "37.3745", "-5.9887"},
            {"Plaza de San Juan de Dios", "Plaza de San Juan de Dios", "Cádiz", "Cádiz", "11005", "36.5293", "-6.2926"},
            {"Playa de la Caleta", "Avenida Duque de Nájera", "Cádiz", "Cádiz", "11002", "36.5308", "-6.3065"},
            {"Parque Genovés", "Avenida Doctor Gómez Ulla", "Cádiz", "Cádiz", "11003", "36.5357", "-6.3048"},
            {"Playa de Valdelagrana", "Paseo Marítimo", "El Puerto de Santa María", "Cádiz", "11500", "36.5740", "-6.2260"},
            {"Plaza de Toros", "Avenida del Ejército", "El Puerto de Santa María", "Cádiz", "11500", "36.5970", "-6.2330"},
            {"Castillo de San Marcos", "Plaza Alfonso X el Sabio", "El Puerto de Santa María", "Cádiz", "11500", "36.5970", "-6.2250"},
            {"Alameda Vieja", "Calle Puerto", "Jerez de la Frontera", "Cádiz", "11403", "36.6798", "-6.1385"},
            {"Plaza del Arenal", "Plaza del Arenal", "Jerez de la Frontera", "Cádiz", "11403", "36.6814", "-6.1375"},
            {"Parque González Hontoria", "Avenida Alcalde Álvaro Domecq", "Jerez de la Frontera", "Cádiz", "11405", "36.6970", "-6.1300"},
            {"Plaza de las Tendillas", "Plaza de las Tendillas", "Córdoba", "Córdoba", "14002", "37.8847", "-4.7797"},
            {"Plaza de la Corredera", "Plaza de la Corredera", "Córdoba", "Córdoba", "14002", "37.8835", "-4.7747"},
            {"Plaza de Bib-Rambla", "Plaza de Bib-Rambla", "Granada", "Granada", "18001", "37.1752", "-3.5998"},
            {"Parque Federico García Lorca", "Camino de Ronda", "Granada", "Granada", "18004", "37.1710", "-3.6100"},
            {"Plaza de la Merced", "Plaza de la Merced", "Málaga", "Málaga", "29012", "36.7236", "-4.4174"},
            {"Muelle Uno", "Paseo del Muelle Uno", "Málaga", "Málaga", "29001", "36.7150", "-4.4140"},
            {"Plaza de las Monjas", "Plaza de las Monjas", "Huelva", "Huelva", "21001", "37.2571", "-6.9506"},
            {"Plaza de la Constitución", "Plaza de la Constitución", "Jaén", "Jaén", "23001", "37.7680", "-3.7880"},
            {"Parque Nicolás Salmerón", "Paseo de San Luis", "Almería", "Almería", "04002", "36.8370", "-2.4690"}
        };

        long existentes = lugarRepository.count();

        for (int i = 0; i < datos.length && existentes < 20; i++) {

            Lugar lugar = new Lugar();

            lugar.setNombre(datos[i][0]);
            lugar.setDireccion(datos[i][1]);
            lugar.setCiudad(datos[i][2]);
            lugar.setProvincia(datos[i][3]);
            lugar.setCodigoPostal(datos[i][4]);

            lugar.setLatitud(Double.parseDouble(datos[i][5]));
            lugar.setLongitud(Double.parseDouble(datos[i][6]));

            lugar.setCapacidad(200 + i * 100);

            lugarRepository.save(lugar);

            existentes++;
        }
    }

    private void crearOrganizadores() {

        String[] nombres = {
            "Eventos del Sur",
            "Cádiz Cultural",
            "Andalucía Fest",
            "Puerto Eventos",
            "Jerez Music",
            "Sevilla Experience",
            "Granada Cultural",
            "Málaga Live",
            "Córdoba Eventos",
            "Huelva Fest",
            "Jaén Cultural",
            "Almería Eventos",
            "Sport Andalucía",
            "Tech Events",
            "Gastro Sur",
            "Arte y Cultura",
            "Festival Mediterráneo",
            "Costa Eventos",
            "Music Experience",
            "Ocio Andaluz"
        };

        long existentes = organizadorRepository.count();

        for (int i = 0; i < nombres.length && existentes < 20; i++) {

            Organizador organizador = new Organizador();

            organizador.setNombre(nombres[i]);

            organizador.setEmail(
                    "organizador" + (i + 1) + "@example.com");

            organizador.setTelefono(
                    String.valueOf(600000001 + i));

            organizador.setDescripcion(
                    "Organizador de prueba especializado en eventos.");

            organizador.setWeb(
                    "https://example.com");

            organizadorRepository.save(organizador);

            existentes++;
        }
    }

    private void crearEventos() {

        List<Lugar> lugares = lugarRepository.findAll();

        List<Organizador> organizadores =
                organizadorRepository.findAll();

        String[] nombres = {
            "Festival de música",
            "Feria gastronómica",
            "Exposición de arte",
            "Torneo deportivo",
            "Conferencia tecnológica",
            "Concierto de rock",
            "Mercado artesanal",
            "Festival de cine",
            "Carrera popular",
            "Feria cultural",
            "Concierto de jazz",
            "Encuentro de desarrolladores",
            "Festival de flamenco",
            "Exposición fotográfica",
            "Ruta gastronómica",
            "Torneo de videojuegos",
            "Festival de verano",
            "Feria del libro",
            "Jornada de emprendimiento",
            "Concierto acústico"
        };

        String[] categorias = {
            "Música",
            "Gastronomía",
            "Arte",
            "Deporte",
            "Tecnología",
            "Música",
            "Cultura",
            "Cine",
            "Deporte",
            "Cultura",
            "Música",
            "Tecnología",
            "Música",
            "Arte",
            "Gastronomía",
            "Tecnología",
            "Música",
            "Cultura",
            "Tecnología",
            "Música"
        };

        long existentes = eventoRepository.count();

        for (int i = 0; existentes < 40; i++) {

            Evento evento = new Evento();

            Lugar lugar = lugares.get(i % lugares.size());

            Organizador organizador =
                    organizadores.get(i % organizadores.size());

            evento.setNombre(
                    nombres[i % nombres.length]
                    + " - " + lugar.getCiudad()
                    + " " + (i + 1));

            evento.setDescripcion(
                    "Evento de prueba organizado por "
                    + organizador.getNombre()
                    + " en " + lugar.getNombre() + ".");

            LocalDateTime fechaInicio =
                    LocalDateTime.now()
                            .plusDays(i + 1)
                            .withHour(18)
                            .withMinute(0)
                            .withSecond(0)
                            .withNano(0);

            evento.setFechaInicio(fechaInicio);
            evento.setFechaFin(fechaInicio.plusHours(3));

            evento.setCategoria(
                    categorias[i % categorias.length]);

            evento.setAforoMaximo(
                    Math.min(100 + i * 10, lugar.getCapacidad()));

            if (i % 5 == 0) {

                evento.setPrecio(BigDecimal.ZERO);

            } else {

                evento.setPrecio(
                        BigDecimal.valueOf(5 + (i % 10) * 5));
            }

            evento.setAireLibre(i % 2 == 0);

            if (i % 10 == 0) {

                evento.setEstado(EstadoEvento.BORRADOR);

            } else if (i % 10 == 1) {

                evento.setEstado(EstadoEvento.CANCELADO);

            } else if (i % 10 == 2) {

                evento.setEstado(EstadoEvento.FINALIZADO);

                evento.setFechaInicio(
                        LocalDateTime.now().minusDays(i + 1));

                evento.setFechaFin(
                        evento.getFechaInicio().plusHours(3));

            } else {

                evento.setEstado(EstadoEvento.PUBLICADO);
            }

            evento.setLugar(lugar);
            evento.setOrganizador(organizador);

            eventoRepository.save(evento);

            existentes++;
        }
    }
}