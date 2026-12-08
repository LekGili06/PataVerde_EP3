package cl.duoc.pataverde.dao;

import cl.duoc.pataverde.conexion.ConexionBD;
import cl.duoc.pataverde.model.Gato;
import cl.duoc.pataverde.model.Mascota;
import cl.duoc.pataverde.model.Perro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MascotaDAOImpl implements MascotaDAO {

    private static final String SQL_OBTENER_TODOS =
            "SELECT m.id, t.descripcion, m.nombre, m.edad, m.peso, "
            + "m.raza, m.vacunado, m.disponible_adopcion, m.vive_exterior "
            + "FROM mascota m JOIN tipo_mascota t ON m.id_tipo = t.id_tipo "
            + "ORDER BY m.id";

    private static final String SQL_INSERTAR =
            "INSERT INTO mascota (id_tipo, nombre, edad, peso, raza, vacunado, "
            + "disponible_adopcion, vive_exterior) "
            + "VALUES ((SELECT id_tipo FROM tipo_mascota WHERE descripcion = ?), ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR =
            "UPDATE mascota SET nombre = ?, edad = ?, peso = ?, raza = ?, vacunado = ?, "
            + "disponible_adopcion = ?, vive_exterior = ? WHERE id = ?";

    private static final String SQL_ELIMINAR = "DELETE FROM mascota WHERE id = ?";

    @Override
    public List<Mascota> obtenerTodos() throws PersistenciaException {
        List<Mascota> mascotas = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_OBTENER_TODOS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mascotas.add(crearMascota(rs));
            }
            return mascotas;
        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException(
                    "No fue posible obtener las mascotas: " + e.getMessage(), e);
        }
    }

    @Override
    public void insertar(Mascota mascota) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setString(1, mascota.getTipo());
            ps.setString(2, mascota.getNombre());
            ps.setInt(3, mascota.getEdad());
            ps.setDouble(4, mascota.getPeso());
            asignarDatosPropios(ps, 5, mascota);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No fue posible registrar la mascota: " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Mascota mascota) throws PersistenciaException {
        int filas;
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            ps.setString(1, mascota.getNombre());
            ps.setInt(2, mascota.getEdad());
            ps.setDouble(3, mascota.getPeso());
            asignarDatosPropios(ps, 4, mascota);
            ps.setInt(8, mascota.getId());
            filas = ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No fue posible actualizar la mascota: " + e.getMessage(), e);
        }
        if (filas == 0) {
            throw new PersistenciaException(
                    "No fue posible actualizar la mascota: no existe una mascota con id "
                    + mascota.getId() + ".");
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        int filas;
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            filas = ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No fue posible eliminar la mascota: " + e.getMessage(), e);
        }
        if (filas == 0) {
            throw new PersistenciaException(
                    "No fue posible eliminar la mascota: no existe una mascota con id " + id + ".");
        }
    }

    private void asignarDatosPropios(PreparedStatement ps, int inicio, Mascota mascota)
            throws SQLException {
        if (mascota instanceof Perro perro) {
            ps.setString(inicio, perro.getRaza());
            ps.setInt(inicio + 1, aNumero(perro.isVacunado()));
            ps.setInt(inicio + 2, aNumero(perro.isDisponibleAdopcion()));
            ps.setNull(inicio + 3, Types.INTEGER);
        } else if (mascota instanceof Gato gato) {
            ps.setNull(inicio, Types.VARCHAR);
            ps.setNull(inicio + 1, Types.INTEGER);
            ps.setNull(inicio + 2, Types.INTEGER);
            ps.setInt(inicio + 3, aNumero(gato.isViveExterior()));
        } else {
            throw new SQLException("Tipo de mascota no soportado: " + mascota.getTipo());
        }
    }

    private Mascota crearMascota(ResultSet rs) throws SQLException {
        String tipo = rs.getString("descripcion");
        String nombre = rs.getString("nombre");
        int edad = rs.getInt("edad");
        double peso = rs.getDouble("peso");

        Mascota mascota;
        if (Perro.TIPO.equals(tipo)) {
            mascota = new Perro(nombre, edad, peso, rs.getString("raza"),
                    rs.getInt("vacunado") == 1, rs.getInt("disponible_adopcion") == 1);
        } else if (Gato.TIPO.equals(tipo)) {
            mascota = new Gato(nombre, edad, peso, rs.getInt("vive_exterior") == 1);
        } else {
            throw new SQLException("Tipo de mascota desconocido en la base de datos: " + tipo);
        }
        mascota.setId(rs.getInt("id"));
        return mascota;
    }

    private int aNumero(boolean valor) {
        return valor ? 1 : 0;
    }
}
