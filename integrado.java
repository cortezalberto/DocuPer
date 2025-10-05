package org.example.entidades;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.example.servicio.CitaException;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

@Entity
@Table(name = "citas")
@Getter
@ToString(exclude = {"paciente", "medico", "sala"})
@NoArgsConstructor
public class Cita implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "medico_id", nullable = false)
    private Medico medico;

    @ManyToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "sala_id", nullable = false)
    private Sala sala;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal costo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Setter
    private EstadoCita estado;

    @Column(length = 1000)
    @Setter
    private String observaciones;

    private Cita(CitaBuilder builder) {
        this.paciente = Objects.requireNonNull(builder.paciente, "El paciente no puede ser nulo");
        this.medico = Objects.requireNonNull(builder.medico, "El médico no puede ser nulo");
        this.sala = Objects.requireNonNull(builder.sala, "La sala no puede ser nula");
        this.fechaHora = Objects.requireNonNull(builder.fechaHora, "La fecha y hora no pueden ser nulas");
        this.costo = Objects.requireNonNull(builder.costo, "El costo no puede ser nulo");
        this.estado = builder.estado != null ? builder.estado : EstadoCita.PROGRAMADA;
        this.observaciones = builder.observaciones != null ? builder.observaciones : "";
    }

    public static class CitaBuilder {
        private Paciente paciente;
        private Medico medico;
        private Sala sala;
        private LocalDateTime fechaHora;
        private BigDecimal costo;
        private EstadoCita estado;
        private String observaciones;

        public CitaBuilder paciente(Paciente paciente) {
            this.paciente = paciente;
            return this;
        }

        public CitaBuilder medico(Medico medico) {
            this.medico = medico;
            return this;
        }

        public CitaBuilder sala(Sala sala) {
            this.sala = sala;
            return this;
        }

        public CitaBuilder fechaHora(LocalDateTime fechaHora) {
            this.fechaHora = fechaHora;
            return this;
        }

        public CitaBuilder costo(BigDecimal costo) {
            this.costo = costo;
            return this;
        }

        public CitaBuilder estado(EstadoCita estado) {
            this.estado = estado;
            return this;
        }

        public CitaBuilder observaciones(String observaciones) {
            this.observaciones = observaciones;
            return this;
        }

        public Cita build() {
            return new Cita(this);
        }
    }

    public static CitaBuilder builder() {
        return new CitaBuilder();
    }

    public Medico getMedico() {
        return medico;
    }

    public Sala getSala() {
        return sala;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public BigDecimal getCosto() {
        return costo;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public void setEstado(EstadoCita estado) {
        this.estado = Objects.requireNonNull(estado, "El estado no puede ser nulo");
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones != null ? observaciones : "";
    }

    public String toCsvString() {
        return String.format("%s,%s,%s,%s,%s,%s,%s",
                paciente.getDni(),
                medico.getDni(),
                sala.getNumero(),
                fechaHora.toString(),
                costo.toString(),
                estado.name(),
                observaciones.replaceAll(",", ";"));
    }

    public static Cita fromCsvString(String csvString,
                                     Map<String, Paciente> pacientes,
                                     Map<String, Medico> medicos,
                                     Map<String, Sala> salas) throws CitaException {
        String[] values = csvString.split(",");
        if (values.length != 7) {
            throw new CitaException("Formato de CSV inválido para Cita: " + csvString);
        }

        String dniPaciente = values[0];
        String dniMedico = values[1];
        String numeroSala = values[2];
        LocalDateTime fechaHora = LocalDateTime.parse(values[3]);
        BigDecimal costo = new BigDecimal(values[4]);
        EstadoCita estado = EstadoCita.valueOf(values[5]);
        String observaciones = values[6].replaceAll(";", ",");

        Paciente paciente = pacientes.get(dniPaciente);
        Medico medico = medicos.get(dniMedico);
        Sala sala = salas.get(numeroSala);

        if (paciente == null) {
            throw new CitaException("Paciente no encontrado: " + dniPaciente);
        }
        if (medico == null) {
            throw new CitaException("Médico no encontrado: " + dniMedico);
        }
        if (sala == null) {
            throw new CitaException("Sala no encontrada: " + numeroSala);
        }

        Cita cita = Cita.builder()
                .paciente(paciente)
                .medico(medico)
                .sala(sala)
                .fechaHora(fechaHora)
                .costo(costo)
                .estado(estado)
                .observaciones(observaciones)
                .build();

        return cita;
    }
}
package org.example.entidades;

import jakarta.persistence.*;
        import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "departamentos")
@Getter
@ToString(exclude = {"hospital", "medicos", "salas"})
@NoArgsConstructor
public class Departamento implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(nullable = false, length = 150)
    private String nombre;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private EspecialidadMedica especialidad;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hospital_id")
    private Hospital hospital;


    @OneToMany(mappedBy = "departamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Medico> medicos = new ArrayList<>();


    @OneToMany(mappedBy = "departamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Sala> salas = new ArrayList<>();


    private Departamento(DepartamentoBuilder builder) {
        // Inicializar colecciones vacías para evitar NullPointerException
        this.medicos = new ArrayList<>();
        this.salas = new ArrayList<>();

        // Validar y asignar campos obligatorios
        this.nombre = validarString(builder.nombre, "El nombre del departamento no puede ser nulo ni vacío");
        this.especialidad = Objects.requireNonNull(builder.especialidad, "La especialidad no puede ser nula");
    }


    public static class DepartamentoBuilder {
        private String nombre;
        private EspecialidadMedica especialidad;


        public DepartamentoBuilder nombre(String nombre) {
            this.nombre = nombre;
            return this;
        }


        public DepartamentoBuilder especialidad(EspecialidadMedica especialidad) {
            this.especialidad = especialidad;
            return this;
        }


        public Departamento build() {
            return new Departamento(this);
        }
    }


    public static DepartamentoBuilder builder() {
        return new DepartamentoBuilder();
    }


    public void setHospital(Hospital hospital) {
        if (this.hospital != hospital) {
            // Remover del hospital anterior si existe
            if (this.hospital != null) {
                this.hospital.getInternalDepartamentos().remove(this);
            }
            // Establecer nuevo hospital
            this.hospital = hospital;
            // Agregar al nuevo hospital si no es null
            if (hospital != null) {
                hospital.getInternalDepartamentos().add(this);
            }
        }
    }


    public void agregarMedico(Medico medico) {
        // Validar que el médico no sea null y no esté duplicado
        if (medico != null && !medicos.contains(medico)) {
            // Agregar a la colección interna
            medicos.add(medico);
            // Mantener consistencia bidireccional
            medico.setDepartamento(this);
        }
    }


    public Sala crearSala(String numero, String tipo) {
        // Crear sala usando builder con este departamento
        Sala sala = Sala.builder()
                .numero(numero)
                .tipo(tipo)
                .departamento(this)
                .build();
        // Agregar a la colección interna
        salas.add(sala);
        return sala;
    }


    public List<Medico> getMedicos() {
        return Collections.unmodifiableList(medicos);
    }


    public List<Sala> getSalas() {
        return Collections.unmodifiableList(salas);
    }


    private String validarString(String valor, String mensajeError) {
        // Validar que no sea null
        Objects.requireNonNull(valor, mensajeError);

        // Validar que no esté vacío (sin espacios)
        if (valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensajeError);
        }

        return valor;
    }
}
package org.example.entidades;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum EspecialidadMedica {

    CARDIOLOGIA("Cardiología"),


    NEUROLOGIA("Neurología"),


    PEDIATRIA("Pediatría"),


    TRAUMATOLOGIA("Traumatología"),


    GINECOLOGIA("Ginecología"),


    UROLOGIA("Urología"),


    OFTALMOLOGIA("Oftalmología"),


    DERMATOLOGIA("Dermatología"),


    PSIQUIATRIA("Psiquiatría"),


    MEDICINA_GENERAL("Medicina General"),


    CIRUGIA_GENERAL("Cirugía General"),


    ANESTESIOLOGIA("Anestesiología");


    private final String descripcion;
}
package org.example.entidades;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum EstadoCita {

    PROGRAMADA("Programada"),


    EN_CURSO("En Curso"),


    COMPLETADA("Completada"),


    CANCELADA("Cancelada"),


    NO_ASISTIO("No Asistió");


    private final String descripcion;
}
package org.example.entidades;

import jakarta.persistence.*;
        import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "historias_clinicas")
@Getter
@ToString(exclude = {"paciente"})
@NoArgsConstructor
public class HistoriaClinica implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(name = "numero_historia", nullable = false, unique = true, length = 50)
    private String numeroHistoria;


    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paciente_id", nullable = false, unique = true)
    private Paciente paciente;


    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;


    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "diagnosticos", joinColumns = @JoinColumn(name = "historia_clinica_id"))
    @Column(name = "diagnostico", length = 500)
    private List<String> diagnosticos = new ArrayList<>();


    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "tratamientos", joinColumns = @JoinColumn(name = "historia_clinica_id"))
    @Column(name = "tratamiento", length = 500)
    private List<String> tratamientos = new ArrayList<>();


    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "alergias", joinColumns = @JoinColumn(name = "historia_clinica_id"))
    @Column(name = "alergia", length = 200)
    private List<String> alergias = new ArrayList<>();


    private HistoriaClinica(HistoriaClinicaBuilder builder) {
        this.diagnosticos = new ArrayList<>();
        this.tratamientos = new ArrayList<>();
        this.alergias = new ArrayList<>();
        this.paciente = Objects.requireNonNull(builder.paciente, "El paciente no puede ser nulo");
        this.fechaCreacion = builder.fechaCreacion != null ? builder.fechaCreacion : LocalDateTime.now();
        this.numeroHistoria = generarNumeroHistoria();
    }


    public static class HistoriaClinicaBuilder {
        private Paciente paciente;
        private LocalDateTime fechaCreacion;


        public HistoriaClinicaBuilder paciente(Paciente paciente) {
            this.paciente = paciente;
            return this;
        }


        public HistoriaClinicaBuilder fechaCreacion(LocalDateTime fechaCreacion) {
            this.fechaCreacion = fechaCreacion;
            return this;
        }


        public HistoriaClinica build() {
            return new HistoriaClinica(this);
        }
    }


    public static HistoriaClinicaBuilder builder() {
        return new HistoriaClinicaBuilder();
    }


    private String generarNumeroHistoria() {
        return "HC-" + paciente.getDni() + "-" + System.currentTimeMillis();
    }


    public void agregarDiagnostico(String diagnostico) {
        if (diagnostico != null && !diagnostico.trim().isEmpty()) {
            diagnosticos.add(diagnostico);
        }
    }


    public void agregarTratamiento(String tratamiento) {
        if (tratamiento != null && !tratamiento.trim().isEmpty()) {
            tratamientos.add(tratamiento);
        }
    }


    public void agregarAlergia(String alergia) {
        if (alergia != null && !alergia.trim().isEmpty()) {
            alergias.add(alergia);
        }
    }


    public List<String> getDiagnosticos() {
        return Collections.unmodifiableList(diagnosticos);
    }


    public List<String> getTratamientos() {
        return Collections.unmodifiableList(tratamientos);
    }


    public List<String> getAlergias() {
        return Collections.unmodifiableList(alergias);
    }

}
package org.example.entidades;

import jakarta.persistence.*;
        import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "hospitales")
@Getter
@ToString(exclude = {"departamentos", "pacientes"})
@NoArgsConstructor
public class Hospital implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(nullable = false, length = 200)
    private String nombre;


    @Column(nullable = false, length = 300)
    private String direccion;


    @Column(nullable = false, length = 20)
    private String telefono;


    @OneToMany(mappedBy = "hospital", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Departamento> departamentos = new ArrayList<>();


    @OneToMany(mappedBy = "hospital", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Paciente> pacientes = new ArrayList<>();


    private Hospital(HospitalBuilder builder) {
        // Inicializar colecciones vacías para evitar NullPointerException
        this.departamentos = new ArrayList<>();
        this.pacientes = new ArrayList<>();

        // Validar y asignar campos obligatorios
        this.nombre = validarString(builder.nombre, "El nombre del hospital no puede ser nulo ni vacío");
        this.direccion = validarString(builder.direccion, "La dirección no puede ser nula ni vacía");
        this.telefono = validarString(builder.telefono, "El teléfono no puede ser nulo ni vacío");
    }


    public static class HospitalBuilder {
        private String nombre;
        private String direccion;
        private String telefono;


        public HospitalBuilder nombre(String nombre) {
            this.nombre = nombre;
            return this;
        }


        public HospitalBuilder direccion(String direccion) {
            this.direccion = direccion;
            return this;
        }


        public HospitalBuilder telefono(String telefono) {
            this.telefono = telefono;
            return this;
        }


        public Hospital build() {
            return new Hospital(this);
        }
    }


    public static HospitalBuilder builder() {
        return new HospitalBuilder();
    }


    public void agregarDepartamento(Departamento departamento) {
        // Validar que el departamento no sea null y no esté duplicado
        if (departamento != null && !departamentos.contains(departamento)) {
            // Agregar a la colección interna
            departamentos.add(departamento);
            // Mantener consistencia bidireccional
            departamento.setHospital(this);
        }
    }


    public void agregarPaciente(Paciente paciente) {
        // Validar que el paciente no sea null y no esté duplicado
        if (paciente != null && !pacientes.contains(paciente)) {
            // Agregar a la colección interna
            pacientes.add(paciente);
            // Mantener consistencia bidireccional
            paciente.setHospital(this);
        }
    }


    public List<Departamento> getDepartamentos() {
        return Collections.unmodifiableList(departamentos);
    }


    public List<Paciente> getPacientes() {
        return Collections.unmodifiableList(pacientes);
    }


    List<Departamento> getInternalDepartamentos() {
        return departamentos;
    }


    List<Paciente> getInternalPacientes() {
        return pacientes;
    }


    private String validarString(String valor, String mensajeError) {
        // Validar que no sea null
        Objects.requireNonNull(valor, mensajeError);

        // Validar que no esté vacío (sin espacios)
        if (valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensajeError);
        }

        return valor;
    }
}
package org.example.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
@Getter
@ToString
@NoArgsConstructor
public class Matricula implements Serializable {

    @Column(name = "numero_matricula", nullable = false, unique = true, length = 20)
    private String numero;


    public Matricula(String numero) {
        this.numero = validarMatricula(numero);
    }


    private String validarMatricula(String numero) {
        // Validar que no sea null
        Objects.requireNonNull(numero, "El número de matrícula no puede ser nulo");
        // Validar formato: MP- seguido de 4 a 6 dígitos
        if (!numero.matches("MP-\\d{4,6}")) {
            throw new IllegalArgumentException("Formato de matrícula inválido. Debe ser como MP-12345");
        }
        return numero;
    }

}
package org.example.entidades;

import jakarta.persistence.*;
        import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "medicos")
@Getter
@SuperBuilder
@NoArgsConstructor
@ToString(exclude = {"departamento", "citas"}, callSuper = true)
public class Medico extends Persona implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Embedded
    private Matricula matricula;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private EspecialidadMedica especialidad;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "departamento_id")
    @Setter
    private Departamento departamento;


    @OneToMany(mappedBy = "medico", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.Builder.Default
    private List<Cita> citas = new ArrayList<>();


    protected Medico(MedicoBuilder<?, ?> builder) {
        // Llamar constructor de Persona para inicializar campos heredados
        super(builder);
        // Crear matrícula validando formato (delegado a constructor de Matricula)
        this.matricula = new Matricula(builder.numeroMatricula);
        // Validar que especialidad no sea nula
        this.especialidad = Objects.requireNonNull(builder.especialidad, "La especialidad no puede ser nula");
        // ⚠️ CRÍTICO: Inicialización explícita requerida con @SuperBuilder
        this.citas = new ArrayList<>();
    }


    public static abstract class MedicoBuilder<C extends Medico, B extends MedicoBuilder<C, B>> extends PersonaBuilder<C, B> {
        private String numeroMatricula;
        private EspecialidadMedica especialidad;


        public B numeroMatricula(String numeroMatricula) {
            this.numeroMatricula = numeroMatricula;
            return self();
        }


        public B especialidad(EspecialidadMedica especialidad) {
            this.especialidad = especialidad;
            return self();
        }
    }


    public void setDepartamento(Departamento departamento) {
        if (this.departamento != departamento) {
            this.departamento = departamento;
        }
    }


    public void addCita(Cita cita) {
        this.citas.add(cita);
    }


    public List<Cita> getCitas() {
        return Collections.unmodifiableList(new ArrayList<>(citas));
    }

}
package org.example.entidades;

import jakarta.persistence.*;
        import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "pacientes")
@Getter
@SuperBuilder
@NoArgsConstructor
@ToString(exclude = {"historiaClinica", "hospital", "citas"}, callSuper = true)
public class Paciente extends Persona implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @OneToOne(mappedBy = "paciente", cascade = CascadeType.ALL, orphanRemoval = true)
    private HistoriaClinica historiaClinica;


    @Column(nullable = false, length = 20)
    private String telefono;


    @Column(nullable = false, length = 300)
    private String direccion;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hospital_id")
    private Hospital hospital;


    @OneToMany(mappedBy = "paciente", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.Builder.Default
    private List<Cita> citas = new ArrayList<>();


    protected Paciente(PacienteBuilder<?, ?> builder) {
        // Llamar constructor de Persona para inicializar campos heredados
        super(builder);
        // Validar y asignar teléfono
        this.telefono = validarString(builder.telefono, "El teléfono no puede ser nulo ni vacío");
        // Validar y asignar dirección
        this.direccion = validarString(builder.direccion, "La dirección no puede ser nula ni vacía");
        // ⚠️ CRÍTICO: Inicialización explícita requerida con @SuperBuilder
        this.citas = new ArrayList<>();
        // ⚠️ CRÍTICO: Crear HistoriaClinica automáticamente para este paciente
        this.historiaClinica = HistoriaClinica.builder()
                .paciente(this)
                .build();
    }


    public static abstract class PacienteBuilder<C extends Paciente, B extends PacienteBuilder<C, B>> extends PersonaBuilder<C, B> {
        private String telefono;
        private String direccion;


        public B telefono(String telefono) {
            this.telefono = telefono;
            return self();
        }


        public B direccion(String direccion) {
            this.direccion = direccion;
            return self();
        }
    }


    public void setHospital(Hospital hospital) {
        if (this.hospital != hospital) {
            // Remover del hospital anterior si existe
            if (this.hospital != null) {
                this.hospital.getInternalPacientes().remove(this);
            }
            // Establecer nuevo hospital
            this.hospital = hospital;
            // Agregar al nuevo hospital si no es null
            if (hospital != null) {
                hospital.getInternalPacientes().add(this);
            }
        }
    }


    public void addCita(Cita cita) {
        this.citas.add(cita);
    }


    public List<Cita> getCitas() {
        return Collections.unmodifiableList(new ArrayList<>(citas));
    }


    private String validarString(String valor, String mensajeError) {
        // Validar que no sea null
        Objects.requireNonNull(valor, mensajeError);
        // Validar que no esté vacío (sin espacios)
        if (valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensajeError);
        }
        return valor;
    }

}
package org.example.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

@Getter
@ToString
@SuperBuilder
@NoArgsConstructor
@MappedSuperclass
public abstract class Persona implements Serializable {

    @Column(nullable = false, length = 100)
    protected String nombre;


    @Column(nullable = false, length = 100)
    protected String apellido;


    @Column(nullable = false, unique = true, length = 8)
    protected String dni;


    @Column(name = "fecha_nacimiento", nullable = false)
    protected LocalDate fechaNacimiento;


    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sangre", nullable = false, length = 15)
    protected TipoSangre tipoSangre;


    protected Persona(PersonaBuilder<?, ?> builder) {
        // Validar y asignar nombre
        this.nombre = validarString(builder.nombre, "El nombre no puede ser nulo ni vacío");
        // Validar y asignar apellido
        this.apellido = validarString(builder.apellido, "El apellido no puede ser nulo ni vacío");
        // Validar formato de DNI (7-8 dígitos)
        this.dni = validarDni(builder.dni);
        // Validar que fecha de nacimiento no sea nula
        this.fechaNacimiento = Objects.requireNonNull(builder.fechaNacimiento, "La fecha de nacimiento no puede ser nula");
        // Validar que tipo de sangre no sea nulo
        this.tipoSangre = Objects.requireNonNull(builder.tipoSangre, "El tipo de sangre no puede ser nulo");
    }


    public String getNombreCompleto() {
        return nombre + " " + apellido;
    }


    public int getEdad() {
        return LocalDate.now().getYear() - fechaNacimiento.getYear();
    }


    private String validarString(String valor, String mensajeError) {
        // Validar que no sea null
        Objects.requireNonNull(valor, mensajeError);
        // Validar que no esté vacío (sin espacios)
        if (valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensajeError);
        }
        return valor;
    }


    private String validarDni(String dni) {
        // Validar que no sea null
        Objects.requireNonNull(dni, "El DNI no puede ser nulo");
        // Validar formato: 7 u 8 dígitos numéricos
        if (!dni.matches("\\d{7,8}")) {
            throw new IllegalArgumentException("El DNI debe tener 7 u 8 dígitos");
        }
        return dni;
    }

}
package org.example.entidades;

import jakarta.persistence.*;
        import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "salas")
@Getter
@ToString(exclude = {"departamento", "citas"})
@NoArgsConstructor
public class Sala implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(nullable = false, unique = true, length = 20)
    private String numero;


    @Column(nullable = false, length = 100)
    private String tipo;


    @ManyToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "departamento_id", nullable = false)
    private Departamento departamento;


    @OneToMany(mappedBy = "sala", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Cita> citas = new ArrayList<>();


    private Sala(SalaBuilder builder) {
        this.citas = new ArrayList<>();
        this.numero = validarString(builder.numero, "El número de sala no puede ser nulo ni vacío");
        this.tipo = validarString(builder.tipo, "El tipo de sala no puede ser nulo ni vacío");
        this.departamento = Objects.requireNonNull(builder.departamento, "El departamento no puede ser nulo");
    }


    public static class SalaBuilder {
        private String numero;
        private String tipo;
        private Departamento departamento;


        public SalaBuilder numero(String numero) {
            this.numero = numero;
            return this;
        }


        public SalaBuilder tipo(String tipo) {
            this.tipo = tipo;
            return this;
        }


        public SalaBuilder departamento(Departamento departamento) {
            this.departamento = departamento;
            return this;
        }


        public Sala build() {
            return new Sala(this);
        }
    }


    public static SalaBuilder builder() {
        return new SalaBuilder();
    }


    public void addCita(Cita cita) {
        this.citas.add(cita);
    }


    public List<Cita> getCitas() {
        return Collections.unmodifiableList(new ArrayList<>(citas));
    }


    private String validarString(String valor, String mensajeError) {
        Objects.requireNonNull(valor, mensajeError);
        if (valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensajeError);
        }
        return valor;
    }

}
package org.example.entidades;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum TipoSangre {

    A_POSITIVO("A+"),


    A_NEGATIVO("A-"),


    B_POSITIVO("B+"),


    B_NEGATIVO("B-"),


    AB_POSITIVO("AB+"),


    AB_NEGATIVO("AB-"),


    O_POSITIVO("O+"),


    O_NEGATIVO("O-");


    private final String descripcion;
}
package org.example.servicio;

import lombok.experimental.StandardException;


@StandardException
public class CitaException extends Exception {
}


package org.example.servicio;

import org.example.entidades.Cita;
import org.example.entidades.Medico;
import org.example.entidades.Paciente;
import org.example.entidades.Sala;

import java.io.*;
        import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CitaManager implements CitaService {
    private final List<Cita> citas = new ArrayList<>();
    private final Map<Paciente, List<Cita>> citasPorPaciente = new ConcurrentHashMap<>();
    private final Map<Medico, List<Cita>> citasPorMedico = new ConcurrentHashMap<>();
    private final Map<Sala, List<Cita>> citasPorSala = new ConcurrentHashMap<>();

    @Override
    public Cita programarCita(Paciente paciente, Medico medico, Sala sala,
                              LocalDateTime fechaHora, BigDecimal costo) throws CitaException {
        validarCita(fechaHora, costo);

        if (!esMedicoDisponible(medico, fechaHora)) {
            throw new CitaException("El médico no está disponible en la fecha y hora solicitadas.");
        }

        if (!esSalaDisponible(sala, fechaHora)) {
            throw new CitaException("La sala no está disponible en la fecha y hora solicitadas.");
        }

        if (!medico.getEspecialidad().equals(sala.getDepartamento().getEspecialidad())) {
            throw new CitaException("La especialidad del médico no coincide con el departamento de la sala.");
        }

        Cita cita = Cita.builder()
                .paciente(paciente)
                .medico(medico)
                .sala(sala)
                .fechaHora(fechaHora)
                .costo(costo)
                .build();
        citas.add(cita);

        actualizarIndicePaciente(paciente, cita);
        actualizarIndiceMedico(medico, cita);
        actualizarIndiceSala(sala, cita);

        paciente.addCita(cita);
        medico.addCita(cita);
        sala.addCita(cita);

        return cita;
    }

    private void validarCita(LocalDateTime fechaHora, BigDecimal costo) throws CitaException {
        if (fechaHora.isBefore(LocalDateTime.now())) {
            throw new CitaException("No se puede programar una cita en el pasado.");
        }

        if (costo.compareTo(BigDecimal.ZERO) <= 0) {
            throw new CitaException("El costo debe ser mayor que cero.");
        }
    }

    private boolean esMedicoDisponible(Medico medico, LocalDateTime fechaHora) {
        List<Cita> citasExistentes = citasPorMedico.get(medico);
        if (citasExistentes != null) {
            for (Cita citaExistente : citasExistentes) {
                if (Math.abs(citaExistente.getFechaHora().compareTo(fechaHora)) < 2) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean esSalaDisponible(Sala sala, LocalDateTime fechaHora) {
        List<Cita> citasExistentes = citasPorSala.get(sala);
        if (citasExistentes != null) {
            for (Cita citaExistente : citasExistentes) {
                if (Math.abs(citaExistente.getFechaHora().compareTo(fechaHora)) < 2) {
                    return false;
                }
            }
        }
        return true;
    }

    private void actualizarIndicePaciente(Paciente paciente, Cita cita) {
        List<Cita> citasPaciente = citasPorPaciente.get(paciente);
        if (citasPaciente == null) {
            citasPaciente = new ArrayList<>();
            citasPorPaciente.put(paciente, citasPaciente);
        }
        citasPaciente.add(cita);
    }

    private void actualizarIndiceMedico(Medico medico, Cita cita) {
        List<Cita> citasMedico = citasPorMedico.get(medico);
        if (citasMedico == null) {
            citasMedico = new ArrayList<>();
            citasPorMedico.put(medico, citasMedico);
        }
        citasMedico.add(cita);
    }

    private void actualizarIndiceSala(Sala sala, Cita cita) {
        List<Cita> citasSala = citasPorSala.get(sala);
        if (citasSala == null) {
            citasSala = new ArrayList<>();
            citasPorSala.put(sala, citasSala);
        }
        citasSala.add(cita);
    }

    @Override
    public List<Cita> getCitasPorPaciente(Paciente paciente) {
        List<Cita> citasPaciente = citasPorPaciente.get(paciente);
        if (citasPaciente != null) {
            return Collections.unmodifiableList(citasPaciente);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public List<Cita> getCitasPorMedico(Medico medico) {
        List<Cita> citasMedico = citasPorMedico.get(medico);
        if (citasMedico != null) {
            return Collections.unmodifiableList(citasMedico);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public List<Cita> getCitasPorSala(Sala sala) {
        List<Cita> citasSala = citasPorSala.get(sala);
        if (citasSala != null) {
            return Collections.unmodifiableList(citasSala);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public void guardarCitas(String filename) throws IOException {

    }

    @Override
    public void cargarCitas(String filename, Map<String, Paciente> pacientes,
                            Map<String, Medico> medicos, Map<String, Sala> salas)
            throws IOException, ClassNotFoundException, CitaException {

    }
}

package org.example.servicio;

import org.example.entidades.*;

        import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface CitaService {
    Cita programarCita(Paciente paciente, Medico medico, Sala sala,
                       LocalDateTime fechaHora, BigDecimal costo) throws CitaException;

    List<Cita> getCitasPorPaciente(Paciente paciente);

    List<Cita> getCitasPorMedico(Medico medico);

    List<Cita> getCitasPorSala(Sala sala);

    void guardarCitas(String filename) throws IOException;

    void cargarCitas(String filename, Map<String, Paciente> pacientes,
                     Map<String, Medico> medicos, Map<String, Sala> salas)
            throws IOException, ClassNotFoundException, CitaException;
}


