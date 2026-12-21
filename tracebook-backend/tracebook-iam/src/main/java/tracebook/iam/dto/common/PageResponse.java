package tracebook.iam.dto.common;

import java.util.List;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class PageResponse<T> {

    public List<T> records;
    public Long total;
}
