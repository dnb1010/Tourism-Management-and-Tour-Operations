package TourSystem.Data;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import TourSystem.Domain.Common.BaseEntity;

public class JsonFileRepository<T extends BaseEntity> extends InMemoryRepository<T> {
    private final Path file;
    private final Type listType;
    private final Gson gson;

    /** file là đường dẫn tương đối, ví dụ Paths.get("data", "bookings.json"). */
    public JsonFileRepository(Path file, Class<T> type) {
        if (file == null) throw new IllegalArgumentException("file không được null");
        if (type == null) throw new IllegalArgumentException("type không được null");
        this.file = file;
        this.listType = TypeToken.getParameterized(List.class, type).getType();
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .create();
        load();
    }

    private void load() {
        if (!Files.exists(file)) return;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            List<T> list = gson.fromJson(reader, listType);
            if (list == null) {
                throw new IllegalStateException("Dữ liệu JSON không phải danh sách: " + file);
            }

            Map<String, T> loaded = new LinkedHashMap<>();
            for (int i = 0; i < list.size(); i++) {
                T entity = list.get(i);
                if (entity == null) {
                    throw new IllegalStateException("Bản ghi null tại vị trí " + i + " trong " + file);
                }
                String id = entity.getId();
                if (id == null || id.isBlank()) {
                    throw new IllegalStateException("Bản ghi thiếu ID tại vị trí " + i + " trong " + file);
                }
                if (loaded.containsKey(id)) {
                    throw new IllegalStateException("ID bị trùng trong " + file + ": " + id);
                }
                loaded.put(id, entity);
            }
            items.putAll(loaded);
        } catch (IOException ex) {
            throw new UncheckedIOException("Không đọc được " + file, ex);
        }
    }

    @Override
    protected void onChanged() { save(); }

    private void save() {
        try {
            Path absolute = file.toAbsolutePath();
            Files.createDirectories(absolute.getParent());
            Path temp = absolute.resolveSibling(absolute.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                gson.toJson(new ArrayList<>(items.values()), listType, writer);
            }
            try {
                Files.move(temp, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Không ghi được " + file, ex);
        }
    }
}
