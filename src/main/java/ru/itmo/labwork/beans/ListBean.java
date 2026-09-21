package ru.itmo.labwork.beans;

import ru.itmo.labwork.model.LabWork;
import ru.itmo.labwork.service.LabWorkService;

import javax.ejb.EJB;
import javax.enterprise.context.SessionScoped;
import javax.inject.Named;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

@Named("listBean")
@SessionScoped
public class ListBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final int SIZE = 10;

    @EJB
    private LabWorkService service;

    private List<LabWork> items = Collections.emptyList();
    private int page;
    private long total;

    private String filterCol = "name";
    private String filterVal = "";
    private String sortCol = "id";
    private boolean sortAsc = true;
    private String msg;

    public void refresh() {
        try {
            total = service.count(filterCol, filterVal);
            int max = Math.max(0, (int) ((total - 1) / SIZE));
            if (page > max) {
                page = max;
            }
            items = service.page(page * SIZE, SIZE, filterCol, filterVal, sortCol, sortAsc);
            msg = null;
        } catch (Exception e) {
            msg = "ошибка: " + e.getMessage();
            items = Collections.emptyList();
        }
    }

    public void filter() {
        page = 0;
        refresh();
    }

    public void sort(String col) {
        if (col.equals(sortCol)) {
            sortAsc = !sortAsc;
        } else {
            sortCol = col;
            sortAsc = true;
        }
        refresh();
    }

    public void next() {
        if ((page + 1L) * SIZE < total) {
            page++;
            refresh();
        }
    }

    public void prev() {
        if (page > 0) {
            page--;
            refresh();
        }
    }

    public String delete(Integer id) {
        try {
            service.delete(id);
            msg = "удалён id=" + id;
            refresh();
        } catch (Exception e) {
            msg = "ошибка: " + e.getMessage();
        }
        return null;
    }

    public int getPageNum() {
        return page + 1;
    }

    public int getPages() {
        if (total == 0) {
            return 1;
        }
        return (int) ((total + SIZE - 1) / SIZE);
    }

    public List<LabWork> getItems() {
        return items;
    }

    public long getTotal() {
        return total;
    }

    public String getFilterCol() {
        return filterCol;
    }

    public void setFilterCol(String filterCol) {
        this.filterCol = filterCol;
    }

    public String getFilterVal() {
        return filterVal;
    }

    public void setFilterVal(String filterVal) {
        this.filterVal = filterVal;
    }

    public String getMsg() {
        return msg;
    }
}
