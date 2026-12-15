package ru.itmo.labwork.service;

import ru.itmo.labwork.model.AppUser;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

@Stateless
public class AuthService {
    @PersistenceContext(unitName = "labworkPU") private EntityManager em;

    public boolean authenticate(String login, String password) {
        AppUser user = em.find(AppUser.class, login);
        byte[] stored = user == null ? new byte[48] : Base64.getDecoder().decode(user.getPasswordHash());
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Arrays.copyOf(stored, 16), 600000, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return user != null && MessageDigest.isEqual(Arrays.copyOfRange(stored, 16, 48), hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }
}
