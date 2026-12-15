package ru.itmo.labwork.beans;

import ru.itmo.labwork.service.AuthService;
import javax.ejb.EJB;
import javax.enterprise.context.RequestScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.inject.Named;
import javax.servlet.http.HttpServletRequest;

@Named
@RequestScoped
public class LoginBean {
    @EJB private AuthService auth;
    private String login;
    private String password;

    public String signIn() {
        FacesContext context = FacesContext.getCurrentInstance();
        if (!auth.authenticate(login, password)) {
            context.addMessage(null, new FacesMessage("Неверный логин или пароль."));
            return null;
        }
        HttpServletRequest request = (HttpServletRequest) context.getExternalContext().getRequest();
        request.getSession();
        request.changeSessionId();
        request.getSession().setAttribute("account", login);
        return "/index.xhtml?faces-redirect=true";
    }

    public String signOut() {
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "/login.xhtml?faces-redirect=true";
    }

    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
