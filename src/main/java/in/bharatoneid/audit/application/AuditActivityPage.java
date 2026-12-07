package in.bharatoneid.audit.application;

import java.util.List;

/** One page of the signed-in account's activity history. */
public record AuditActivityPage(List<RecentActivity> items, int page, int totalPages,
        long totalItems, int pageSize) {
    public boolean hasNext() {
        return page + 1 < totalPages;
    }

    public boolean hasPrevious() {
        return page > 0;
    }
}
