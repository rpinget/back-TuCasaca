package com.tucasaca.tienda.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tucasaca.tienda.dto.CasacaDTO;
import com.tucasaca.tienda.dto.CasacaRequestDTO;
import com.tucasaca.tienda.exception.OperacionNoPermitidaException;
import com.tucasaca.tienda.exception.PrecioNegativoException;
import com.tucasaca.tienda.exception.ResourceNotFoundException;
import com.tucasaca.tienda.mapper.CasacaMapper;
import com.tucasaca.tienda.model.Casaca;
import com.tucasaca.tienda.model.Equipo;
import com.tucasaca.tienda.model.Liga;
import com.tucasaca.tienda.model.Usuario;
import com.tucasaca.tienda.repository.CasacaRepository;
import com.tucasaca.tienda.repository.EquipoRepository;
import com.tucasaca.tienda.repository.LigaRepository;
import com.tucasaca.tienda.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CasacaServiceTest {

    @Mock
    private CasacaRepository casacaRepository;
    @Mock
    private EquipoRepository equipoRepository;
    @Mock
    private LigaRepository ligaRepository;
    @Mock
    private CasacaMapper casacaMapper;
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CasacaService casacaService;

    // ---------- helpers ----------
    private CasacaRequestDTO requestValido() {
        CasacaRequestDTO dto = new CasacaRequestDTO();
        dto.setEquipoId(1L);
        dto.setLigaId(1L);
        dto.setTalle("M");
        dto.setPrecio(new BigDecimal("100.00"));
        dto.setStock(5);
        return dto;
    }

    private Casaca casacaConCreador(String emailCreador) {
        Usuario creador = new Usuario();
        creador.setEmail(emailCreador);
        Casaca casaca = new Casaca();
        casaca.setId(1L);
        casaca.setCreador(creador);
        return casaca;
    }

    // 1) ERROR: buscar una casaca por id inexistente -> ResourceNotFoundException (HTTP 404)
    @Test
    void getCasacaById_inexistente_lanzaResourceNotFound() {
        when(casacaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> casacaService.getCasacaById(99L));
    }

    // 2) VALIDACION: alta con precio negativo -> PrecioNegativoException (HTTP 400)
    @Test
    void saveCasaca_precioNegativo_lanzaPrecioNegativo() {
        CasacaRequestDTO dto = requestValido();
        dto.setPrecio(new BigDecimal("-10.00"));

        assertThrows(PrecioNegativoException.class, () -> casacaService.saveCasaca(dto));
    }

    // 3) EXITO: alta feliz -> resuelve equipo/liga, guarda y devuelve el DTO mapeado
    @Test
    void saveCasaca_datosValidos_guardaYDevuelveDTO() {
        CasacaRequestDTO dto = requestValido();
        Equipo equipo = new Equipo();
        Liga liga = new Liga();
        Casaca entity = new Casaca();
        CasacaDTO esperado = Mockito.mock(CasacaDTO.class);

        when(equipoRepository.findById(1L)).thenReturn(Optional.of(equipo));
        when(ligaRepository.findById(1L)).thenReturn(Optional.of(liga));
        when(casacaMapper.toEntity(dto, equipo, liga)).thenReturn(entity);
        when(casacaRepository.save(entity)).thenReturn(entity);
        when(casacaMapper.toDTO(entity)).thenReturn(esperado);

        CasacaDTO resultado = casacaService.saveCasaca(dto);

        assertEquals(esperado, resultado);
        verify(casacaRepository).save(entity);
    }

    // 4) SEGURIDAD: editar una casaca ajena sin ser admin -> OperacionNoPermitidaException (HTTP 403)
    @Test
    void updateCasaca_ajena_noCreadorNiAdmin_lanzaOperacionNoPermitida() {
        Casaca ajena = casacaConCreador("otro@tucasaca.com");
        when(casacaRepository.findById(1L)).thenReturn(Optional.of(ajena));

        assertThrows(OperacionNoPermitidaException.class,
                () -> casacaService.updateCasaca(1L, requestValido(), "ana.gomez@tucasaca.com", false));
        verify(casacaRepository, never()).save(any());
    }

    // 5) EXITO: un admin puede editar cualquier casaca (saltea el chequeo de ownership)
    @Test
    void updateCasaca_comoAdmin_actualizaCasacaAjena() {
        Casaca ajena = casacaConCreador("otro@tucasaca.com");
        CasacaDTO esperado = Mockito.mock(CasacaDTO.class);
        when(casacaRepository.findById(1L)).thenReturn(Optional.of(ajena));
        when(casacaRepository.save(ajena)).thenReturn(ajena);
        when(casacaMapper.toDTO(ajena)).thenReturn(esperado);

        CasacaRequestDTO soloJugador = new CasacaRequestDTO();
        soloJugador.setJugador("Insua");

        CasacaDTO resultado = casacaService.updateCasaca(1L, soloJugador, "admin@tucasaca.com", true);

        assertEquals(esperado, resultado);
        verify(casacaRepository).save(ajena);
    }
}
