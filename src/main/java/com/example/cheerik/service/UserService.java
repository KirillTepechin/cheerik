package com.example.cheerik.service;

import com.example.cheerik.dto.UserDto;
import com.example.cheerik.model.User;
import com.example.cheerik.repository.UserRepository;
import com.example.cheerik.util.error.UserNotFoundException;
import com.example.cheerik.util.validation.ValidationException;
import com.example.cheerik.util.validation.ValidatorUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class UserService implements UserDetailsService {
    private static final Pattern LOGIN_PATTERN = Pattern.compile("^[\\p{L}\\p{N}_.-]{3,64}$");
    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_AVATAR_SIZE = 2 * 1024 * 1024;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ValidatorUtil validatorUtil;
    private final Path uploadDir;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       ValidatorUtil validatorUtil,
                       @Value("${app.upload-dir:./img}") String uploadDir) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.validatorUtil = validatorUtil;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public User findByLogin(String login) {
        if (login == null || login.isBlank()) {
            return null;
        }
        return userRepository.findByLoginIgnoreCase(login.trim()).orElse(null);
    }

    @Transactional(readOnly = true)
    public User getByLogin(String login) {
        User user = findByLogin(login);
        if (user == null) {
            throw new UserNotFoundException(login == null ? "" : login);
        }
        return user;
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    public Path getUploadDir() {
        return uploadDir;
    }

    @Transactional
    public User createUser(String rawLogin, String password, String passwordConfirm) {
        String login = rawLogin == null ? null : rawLogin.trim();
        if (login == null || !LOGIN_PATTERN.matcher(login).matches()) {
            throw new ValidationException("Логин должен быть от 3 до 64 символов и содержать только буквы, цифры, точку, дефис или подчёркивание");
        }
        validatePassword(password);
        if (!Objects.equals(password, passwordConfirm)) {
            throw new ValidationException("Пароли не совпадают");
        }
        if (userRepository.existsByLoginIgnoreCase(login)) {
            throw new ValidationException(String.format("Пользователь '%s' уже существует", login));
        }
        final User user = new User(login, passwordEncoder.encode(password));
        validatorUtil.validate(user);
        return userRepository.save(user);
    }

    @Transactional
    public User updateProfile(Long userId, String password, MultipartFile file) {
        final User user = getById(userId);
        if (password != null && !password.isBlank()) {
            validatePassword(password);
            user.setPassword(passwordEncoder.encode(password));
        }
        if (file != null && !file.isEmpty()) {
            String newFilename = storeAvatar(file);
            String oldFilename = user.getFilename();
            user.setFilename(newFilename);
            userRepository.save(user);
            deleteOldAvatar(oldFilename);
            return user;
        }
        return userRepository.save(user);
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 6 || password.length() > 64) {
            throw new ValidationException("Пароль должен быть от 6 до 64 символов");
        }
    }

    private String storeAvatar(MultipartFile file) {
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new ValidationException("Размер файла не должен превышать 2 МБ");
        }
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null) {
            int dot = originalFilename.lastIndexOf('.');
            if (dot >= 0) {
                extension = originalFilename.substring(dot + 1).toLowerCase(Locale.ROOT);
            }
        }
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            throw new ValidationException("Допустимые форматы изображений: jpg, jpeg, png, gif, webp");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new ValidationException("Файл должен быть изображением");
        }
        String filename = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(filename).normalize();
            if (!target.startsWith(uploadDir)) {
                throw new ValidationException("Некорректное имя файла");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось сохранить файл", e);
        }
        return filename;
    }

    private void deleteOldAvatar(String filename) {
        if (filename == null || filename.isBlank() || "default.jpg".equals(filename)) {
            return;
        }
        Path oldFile = uploadDir.resolve(filename).normalize();
        if (!oldFile.startsWith(uploadDir)) {
            return;
        }
        try {
            Files.deleteIfExists(oldFile);
        } catch (IOException ignored) {
            // старый аватар не критичен для работы приложения
        }
    }

    @Transactional(readOnly = true)
    public Page<UserDto> findAllPages(int page, int size) {
        return userRepository.findAll(PageRequest.of(page - 1, size, Sort.by("id").ascending()))
                .map(UserDto::new);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        final User user = findByLogin(username);
        if (user == null) {
            throw new UsernameNotFoundException(username);
        }
        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Transactional
    public void subscribe(Long subscriberId, Long channelId) {
        if (Objects.equals(subscriberId, channelId)) {
            throw new ValidationException("Нельзя подписаться на самого себя");
        }
        User subscriber = getById(subscriberId);
        User channel = getById(channelId);
        channel.getSubscribers().add(subscriber);
        subscriber.getSubscriptions().add(channel);
    }

    @Transactional
    public void unsubscribe(Long subscriberId, Long channelId) {
        User subscriber = getById(subscriberId);
        User channel = getById(channelId);
        channel.getSubscribers().remove(subscriber);
        subscriber.getSubscriptions().remove(channel);
    }

    @Transactional(readOnly = true)
    public Page<UserDto> findSubscriptions(int page, int size, Long userId) {
        Pageable pageable = PageRequest.of(page - 1, size);
        return userRepository.findSubscriptions(pageable, userId);
    }

    @Transactional(readOnly = true)
    public Page<UserDto> findSubscribers(int page, int size, Long userId) {
        Pageable pageable = PageRequest.of(page - 1, size);
        return userRepository.findSubscribers(pageable, userId);
    }

    @Transactional(readOnly = true)
    public List<Long> getSubscriptionIds(Long userId) {
        return userRepository.findSubscriptionIds(userId);
    }

    @Transactional(readOnly = true)
    public long countSubscriptions(Long userId) {
        return userRepository.countSubscriptions(userId);
    }

    @Transactional(readOnly = true)
    public long countSubscribers(Long userId) {
        return userRepository.countSubscribers(userId);
    }

    @Transactional(readOnly = true)
    public List<UserDto> findContacts(String query, Long currentUserId) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String pattern = "%" + normalized + "%";
        return userRepository.findContacts(PageRequest.of(0, 30), pattern, currentUserId);
    }
}
