package ru.job4j.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;
import ru.job4j.model.User;
import ru.job4j.service.UserService;
import ru.job4j.utility.TimeUtility;

import java.util.List;
import java.util.Optional;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

public class UserControllerTest {
    private UserController userController;
    private UserService userService;
    private User user;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        userController = new UserController(userService);
        user = new User(1, "login", "pass", "name", null, null);
    }

    @Test
    public void whenGetRegistrationPageThenReceiveRegisterPage() {
        Model model = new ConcurrentModel();
        String view = userController.getRegistrationPage(model);

        assertThat(view).isEqualTo("users/register");

        assertThat((List<TimeZone>) model.getAttribute("zones")).isEqualTo(TimeUtility.getAllTimeZones());
        assertThat((TimeZone) model.getAttribute("defaultZone")).isEqualTo(TimeUtility.getDefaultTimeZone());
    }

    @Test
    public void whenRegisterThenCreateUser() {
        String view = userController.register(user);
        assertThat(view).isEqualTo("redirect:/users/login");
        verify(userService).create(user);
        assertThat(user.getTimezone()).isEqualTo(TimeZone.getDefault().getID());
    }

    @Test
    public void whenGetLoginPageThenReceiveLoginPage() {
        String view = userController.getLoginPage();
        assertThat(view).isEqualTo("users/login");
    }

    @Test
    public void whenLoginUserThenSetAttributeUserAndGoToPostsList() {
        when(userService.findByLoginAndPassword(user.getLogin(), user.getPassword())).thenReturn(Optional.of(user));
        MockHttpServletRequest request = new MockHttpServletRequest();
        ConcurrentModel model = new ConcurrentModel();
        String view = userController.loginUser(user, request, model);
        assertThat(view).isEqualTo("redirect:/posts");

        assertThat(request.getSession().getAttribute("user")).isEqualTo(user);
    }

    @Test
    public void whenLoginUserWithWrongPasswordThenReceiveLoginPageWithError() {
        when(userService.findByLoginAndPassword("login", "wrongPass")).thenReturn(Optional.empty());

        User wrongUser = new User(1, "login", "wrongPass", null, null, List.of());

        MockHttpServletRequest request = new MockHttpServletRequest();
        ConcurrentModel model = new ConcurrentModel();
        String view = userController.loginUser(wrongUser, request, model);

        assertThat(view).isEqualTo("users/login");
        assertThat(model.getAttribute("error")).isEqualTo("неверный логин или пароль");
        assertThat(request.getSession().getAttribute("user")).isNull();
    }

    @Test
    public void whenLogOutUserThenSessionIsInvalidated() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user);
        request.setSession(session);

        String view = userController.logOutUser(request);
        assertThat(view).isEqualTo("redirect:/users/login");

        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    public void whenRegisterWithExistingTimezoneThenPreserveIt() {
        User userWithZone = new User(1, "login", "pass", "name", "Europe/Moscow", null);
        String view = userController.register(userWithZone);
        assertThat(view).isEqualTo("redirect:/users/login");
        verify(userService).create(userWithZone);
        assertThat(userWithZone.getTimezone()).isEqualTo("Europe/Moscow");
    }
}