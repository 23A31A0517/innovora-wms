package com.inventory.service;

import com.inventory.dao.SearchDAO;

import java.util.List;
import java.util.Map;

public class SearchService {

    private final SearchDAO searchDAO;

    public SearchService() {
        searchDAO = new SearchDAO();
    }

    public Map<String, List<Map<String, String>>> globalSearch(String query) {
        return searchDAO.globalSearch(query);
    }

    public Map<String, List<Map<String, String>>> globalSearch(String query, Integer warehouseId,
                                                               boolean includeOrders, boolean includeSuppliers) {
        return searchDAO.globalSearch(query, warehouseId, includeOrders, includeSuppliers);
    }
}
