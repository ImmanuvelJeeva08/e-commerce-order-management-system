package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.config.DashboardQueryJdbcClient;
import com.example.e_commerce_order_management_system.entity.DashboardWidget;
import com.example.e_commerce_order_management_system.enums.DashboardWidgetChartType;
import com.example.e_commerce_order_management_system.exception.DashboardWidgetNotFoundException;
import com.example.e_commerce_order_management_system.repository.DashboardWidgetRepository;
import com.example.e_commerce_order_management_system.requestDTO.DashboardWidgetRequest;
import com.example.e_commerce_order_management_system.responseDTO.DashboardWidgetQueryResult;
import com.example.e_commerce_order_management_system.responseDTO.DashboardWidgetResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardWidgetService {

    private static final int MAX_ROWS = 100;
    private static final int QUERY_TIMEOUT_SECONDS = 3;

    private final DashboardWidgetRepository repository;
    private final DashboardWidgetSqlValidator sqlValidator;
    private final DashboardQueryJdbcClient dashboardJdbc;

    @Transactional(readOnly = true)
    public List<DashboardWidgetResponse> findAll() {
        return repository.findAllByOrderByDisplayOrderAscCreatedAtAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<DashboardWidgetResponse> findActive() {
        return repository.findAllByActiveTrueOrderByDisplayOrderAscCreatedAtAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public DashboardWidgetResponse create(DashboardWidgetRequest request) {
        sqlValidator.validate(request.querySql());
        DashboardWidget widget = new DashboardWidget();
        apply(widget, request);
        return toResponse(repository.save(widget));
    }

    @Transactional
    public DashboardWidgetResponse update(String uuid, DashboardWidgetRequest request) {
        sqlValidator.validate(request.querySql());
        DashboardWidget widget = findEntity(uuid);
        apply(widget, request);
        return toResponse(repository.save(widget));
    }

    @Transactional
    public void delete(String uuid) {
        repository.delete(findEntity(uuid));
    }

    @Transactional(readOnly = true, timeout = 5)
    public DashboardWidgetQueryResult preview(String sql) {
        return execute(sql);
    }

    @Transactional(readOnly = true, timeout = 5)
    public DashboardWidgetQueryResult executeWidget(String uuid) {
        DashboardWidget widget = findEntity(uuid);
        if (!widget.isActive()) {
            throw new IllegalArgumentException("This widget is currently inactive.");
        }
        return execute(widget.getQuerySql());
    }

    private DashboardWidgetQueryResult execute(String sql) {
        sqlValidator.validate(sql);
        try {
            return dashboardJdbc.jdbcTemplate().execute((ConnectionCallback<DashboardWidgetQueryResult>) connection -> {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
                    statement.setMaxRows(MAX_ROWS + 1);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        ResultSetMetaData metadata = resultSet.getMetaData();
                        int columnCount = metadata.getColumnCount();
                        List<String> columns = new ArrayList<>(columnCount);
                        for (int i = 1; i <= columnCount; i++) {
                            columns.add(metadata.getColumnLabel(i));
                        }

                        List<Map<String, Object>> rows = new ArrayList<>();
                        boolean truncated = false;
                        while (resultSet.next()) {
                            if (rows.size() == MAX_ROWS) {
                                truncated = true;
                                break;
                            }
                            Map<String, Object> row = new LinkedHashMap<>();
                            for (int i = 1; i <= columnCount; i++) {
                                row.put(columns.get(i - 1), resultSet.getObject(i));
                            }
                            rows.add(row);
                        }
                        return new DashboardWidgetQueryResult(
                                columns, rows, rows.size(), truncated, LocalDateTime.now()
                        );
                    }
                }
            });
        } catch (BadSqlGrammarException ex) {
            throw new IllegalArgumentException("SQL could not be executed. Verify the table names, column names, and query syntax.", ex);
        } catch (QueryTimeoutException ex) {
            throw new IllegalArgumentException("The query exceeded the 3-second execution limit.", ex);
        }
    }

    private DashboardWidget findEntity(String uuid) {
        return repository.findById(uuid)
                .orElseThrow(() -> new DashboardWidgetNotFoundException("Dashboard widget was not found."));
    }

    private void apply(DashboardWidget widget, DashboardWidgetRequest request) {
        widget.setTitle(request.title().trim());
        widget.setDescription(request.description() == null ? "" : request.description().trim());
        widget.setQuerySql(request.querySql().trim());
        widget.setChartType(request.chartType() == null ? DashboardWidgetChartType.GRID_TABLE : request.chartType());
        widget.setGridColumns(request.gridColumns() == null ? 2 : request.gridColumns());
        widget.setDisplayOrder(request.displayOrder() == null ? 0 : request.displayOrder());
        widget.setActive(request.active() == null || request.active());
    }

    private DashboardWidgetResponse toResponse(DashboardWidget widget) {
        return new DashboardWidgetResponse(
                widget.getUuid(), widget.getTitle(), widget.getDescription(), widget.getQuerySql(),
                widget.getChartType(), widget.getGridColumns(), widget.getDisplayOrder(),
                widget.isActive(), widget.getCreatedAt(), widget.getUpdatedAt()
        );
    }
}
