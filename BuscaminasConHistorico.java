import java.util.Random;
import java.util.Scanner;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;

public class BuscaminasConHistorico {
    private static final int FILAS = 8;
    private static final int COLUMNAS = 8;
    private static final int MINAS = 10;
    private static final String ARCHIVO_HISTORICO = "historico_buscaminas.txt";
    
    private char[][] tableroVisible;
    private boolean[][] minas;
    private boolean[][] descubierto;
    private boolean[][] marcado;
    private List<String> historicoPartidas;
    private List<String> historicoMovimientos;
    
    public BuscaminasConHistorico() {
        tableroVisible = new char[FILAS][COLUMNAS];
        minas = new boolean[FILAS][COLUMNAS];
        descubierto = new boolean[FILAS][COLUMNAS];
        marcado = new boolean[FILAS][COLUMNAS];
        historicoPartidas = new ArrayList<>();
        historicoMovimientos = new ArrayList<>();
        cargarHistorico();
    }
    
    private void cargarHistorico() {
        try (BufferedReader br = new BufferedReader(new FileReader(ARCHIVO_HISTORICO))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                historicoPartidas.add(linea);
            }
        } catch (IOException e) {
            // El archivo no existe aún, se creará con la primera partida
        }
    }
    
    private void inicializarJuego() {
        // Inicializar tablero
        for (int i = 0; i < FILAS; i++) {
            for (int j = 0; j < COLUMNAS; j++) {
                tableroVisible[i][j] = '#';
                descubierto[i][j] = false;
                marcado[i][j] = false;
                minas[i][j] = false;
            }
        }
        
        // Colocar minas aleatoriamente
        Random rand = new Random();
        int minasColocadas = 0;
        while (minasColocadas < MINAS) {
            int fila = rand.nextInt(FILAS);
            int col = rand.nextInt(COLUMNAS);
            if (!minas[fila][col]) {
                minas[fila][col] = true;
                minasColocadas++;
            }
        }
        
        // Inicializar histórico de movimientos
        historicoMovimientos.clear();
        historicoMovimientos.add("Inicio de partida: " + 
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
    }
    
    private void mostrarTablero() {
        System.out.print("  ");
        for (int j = 0; j < COLUMNAS; j++) {
            System.out.print(j + " ");
        }
        System.out.println();
        
        for (int i = 0; i < FILAS; i++) {
            System.out.print((char)('A' + i) + " ");
            for (int j = 0; j < COLUMNAS; j++) {
                System.out.print(tableroVisible[i][j] + " ");
            }
            System.out.println();
        }
    }
    
    private int contarMinasAlrededor(int fila, int col) {
        int count = 0;
        for (int i = Math.max(0, fila-1); i <= Math.min(FILAS-1, fila+1); i++) {
            for (int j = Math.max(0, col-1); j <= Math.min(COLUMNAS-1, col+1); j++) {
                if (minas[i][j] && !(i == fila && j == col)) {
                    count++;
                }
            }
        }
        return count;
    }
    
    private void descubrirCasilla(int fila, int col) {
        if (fila < 0 || fila >= FILAS || col < 0 || col >= COLUMNAS || descubierto[fila][col]) {
            return;
        }
        
        descubierto[fila][col] = true;
        
        if (minas[fila][col]) {
            return;
        }
        
        int minasCercanas = contarMinasAlrededor(fila, col);
        tableroVisible[fila][col] = minasCercanas == 0 ? ' ' : (char)(minasCercanas + '0');
        
        if (minasCercanas == 0) {
            for (int i = fila-1; i <= fila+1; i++) {
                for (int j = col-1; j <= col+1; j++) {
                    descubrirCasilla(i, j);
                }
            }
        }
    }
    
    private void jugarPartida() {
        Scanner sc = new Scanner(System.in);
        String fechaInicio = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        boolean resultado = false;
        
        try {
            while (true) {
                mostrarTablero();
                System.out.println("\nOpciones:");
                System.out.println("- Ingresa acción (D para descubrir, M para marcar) y coordenada (ej: D A5)");
                System.out.println("- H: Ver movimientos de esta partida");
                System.out.println("- S: Salir al menú principal");
                System.out.print("Tu elección: ");
                
                String input = sc.nextLine().toUpperCase();
                
                if (input.equals("H")) {
                    mostrarMovimientos();
                    continue;
                }
                
                if (input.equals("S")) {
                    System.out.println("Partida no terminada guardada como abandonada.");
                    resultado = false;
                    break;
                }
                
                String[] partes = input.split(" ");
                if (partes.length != 2) {
                    System.out.println("Formato incorrecto. Usa: [D/M] [Coordenada]");
                    continue;
                }
                
                String accion = partes[0];
                String coord = partes[1];
                
                if (!accion.equals("D") && !accion.equals("M")) {
                    System.out.println("Acción no válida. Usa D o M.");
                    continue;
                }
                
                if (coord.length() < 2) {
                    System.out.println("Coordenada inválida.");
                    continue;
                }
                
                int fila = coord.charAt(0) - 'A';
                int col;
                try {
                    col = Integer.parseInt(coord.substring(1));
                } catch (NumberFormatException e) {
                    System.out.println("Coordenada inválida.");
                    continue;
                }
                
                if (fila < 0 || fila >= FILAS || col < 0 || col >= COLUMNAS) {
                    System.out.println("Coordenada fuera de rango.");
                    continue;
                }
                
                // Registrar movimiento
                String registroMov = String.format("%s - %s %s - Tablero: %s", 
                    new SimpleDateFormat("HH:mm:ss").format(new Date()),
                    accion, 
                    coord,
                    obtenerEstadoTablero());
                historicoMovimientos.add(registroMov);
                
                if (accion.equals("D")) {
                    if (minas[fila][col]) {
                        System.out.println("¡BOOM! Has perdido.");
                        revelarMinas();
                        mostrarTablero();
                        resultado = false;
                        break;
                    }
                    
                    descubrirCasilla(fila, col);
                    
                    if (verificarVictoria()) {
                        System.out.println("¡Felicidades! Has ganado.");
                        mostrarTablero();
                        resultado = true;
                        break;
                    }
                } else if (accion.equals("M")) {
                    marcado[fila][col] = !marcado[fila][col];
                    tableroVisible[fila][col] = marcado[fila][col] ? 'F' : '#';
                }
            }
        } finally {
            // Registrar la partida al finalizar
            String registro = String.format("Partida: %s - Resultado: %s - Minas: %d - Tablero: %dx%d",
                fechaInicio,
                resultado ? "Ganada" : (resultado == false ? "Perdida" : "Abandonada"),
                MINAS,
                FILAS,
                COLUMNAS);
            
            historicoPartidas.add(registro);
            guardarHistorico(registro);
        }
    }
    
    private boolean verificarVictoria() {
        for (int i = 0; i < FILAS; i++) {
            for (int j = 0; j < COLUMNAS; j++) {
                if (!minas[i][j] && !descubierto[i][j]) {
                    return false;
                }
            }
        }
        return true;
    }
    
    private void revelarMinas() {
        for (int i = 0; i < FILAS; i++) {
            for (int j = 0; j < COLUMNAS; j++) {
                if (minas[i][j]) {
                    tableroVisible[i][j] = 'X';
                }
            }
        }
    }
    
    private void guardarHistorico(String registro) {
        try (FileWriter fw = new FileWriter(ARCHIVO_HISTORICO, true);
             BufferedWriter bw = new BufferedWriter(fw);
             PrintWriter out = new PrintWriter(bw)) {
            out.println(registro);
        } catch (IOException e) {
            System.err.println("Error al guardar el histórico: " + e.getMessage());
        }
    }
    
    private void mostrarHistorico() {
        System.out.println("\n--- HISTÓRICO DE PARTIDAS ---");
        if (historicoPartidas.isEmpty()) {
            System.out.println("No hay partidas registradas aún.");
            return;
        }
        
        for (String partida : historicoPartidas) {
            System.out.println(partida);
        }
    }
    
    private void mostrarMovimientos() {
        System.out.println("\n--- MOVIMIENTOS EN ESTA PARTIDA ---");
        if (historicoMovimientos.isEmpty()) {
            System.out.println("No hay movimientos registrados aún.");
            return;
        }
        
        for (String mov : historicoMovimientos) {
            System.out.println(mov);
        }
    }
    
    private void mostrarEstadisticas() {
        int partidasGanadas = 0;
        int partidasPerdidas = 0;
        int partidasAbandonadas = 0;
        
        for (String partida : historicoPartidas) {
            if (partida.contains("Ganada")) partidasGanadas++;
            else if (partida.contains("Perdida")) partidasPerdidas++;
            else if (partida.contains("Abandonada")) partidasAbandonadas++;
        }
        
        int total = partidasGanadas + partidasPerdidas + partidasAbandonadas;
        if (total > 0) {
            System.out.println("\n--- ESTADÍSTICAS ---");
            System.out.println("Partidas jugadas: " + total);
            System.out.println("Partidas ganadas: " + partidasGanadas + 
                             " (" + (partidasGanadas*100/total) + "%)");
            System.out.println("Partidas perdidas: " + partidasPerdidas + 
                             " (" + (partidasPerdidas*100/total) + "%)");
            System.out.println("Partidas abandonadas: " + partidasAbandonadas + 
                             " (" + (partidasAbandonadas*100/total) + "%)");
        } else {
            System.out.println("No hay partidas registradas para mostrar estadísticas.");
        }
    }
    
    private String obtenerEstadoTablero() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < FILAS; i++) {
            for (int j = 0; j < COLUMNAS; j++) {
                sb.append(tableroVisible[i][j]);
            }
        }
        return sb.toString();
    }
    
    public static void main(String[] args) {
        BuscaminasConHistorico juego = new BuscaminasConHistorico();
        Scanner sc = new Scanner(System.in);
        
        while (true) {
            System.out.println("\n=== BUSCAMINAS CON HISTÓRICO ===");
            System.out.println("1. Jugar nueva partida");
            System.out.println("2. Ver histórico de partidas");
            System.out.println("3. Ver estadísticas");
            System.out.println("4. Salir");
            System.out.print("Seleccione una opción: ");
            
            try {
                int opcion = sc.nextInt();
                sc.nextLine(); // Limpiar buffer
                
                switch (opcion) {
                    case 1:
                        juego.inicializarJuego();
                        juego.jugarPartida();
                        break;
                    case 2:
                        juego.mostrarHistorico();
                        break;
                    case 3:
                        juego.mostrarEstadisticas();
                        break;
                    case 4:
                        System.out.println("¡Gracias por jugar!");
                        return;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                System.out.println("Entrada no válida.");
                sc.nextLine(); // Limpiar buffer en caso de error
            }
        }
    }
}