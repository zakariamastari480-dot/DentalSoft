package ma.dentalPro.dto.billing;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {
    private List<T> items;
    private int page;
    private int pageSize;
    private long totalElements;

    public int getTotalPages() {
        return pageSize <= 0 ? 1 : (int) Math.max(1, Math.ceil((double) totalElements / pageSize));
    }
}