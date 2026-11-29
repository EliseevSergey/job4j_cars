package ru.job4j.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import ru.job4j.dto.PostForm;
import ru.job4j.model.*;
import ru.job4j.service.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

public class PostControllerTest {
    private PostController postController;
    private PostFacade postFacade;
    private PostService postService;
    private BrandService brandService;
    private ColorService colorService;
    private FuelService fuelService;
    private ModelService modelService;
    private FileService fileService;

    private User user;
    private User user2;
    private Car car;
    private Post postWithPhoto;
    private Post postWithoutPhoto;
    private Post outOfLastDayPost;

    private Brand brand1;
    private Brand brand2;
    private Model model1;
    private Model model2;
    private Fuel fuel1;
    private Fuel fuel2;

    private Color color1;
    private Color color2;

    @BeforeEach
    void setUp() {
        postFacade = mock(PostFacade.class);
        postService = mock(PostService.class);
        brandService = mock(BrandService.class);
        colorService = mock(ColorService.class);
        fuelService = mock(FuelService.class);
        modelService = mock(ModelService.class);
        fileService = mock(FileService.class);

        postController =
                new PostController(
                        postFacade, postService, brandService, colorService, fuelService, modelService, fileService);

        brand1 = new Brand(1, "Toyota", List.of());
        brand2 = new Brand(2, "BMW", List.of());
        model1 = new Model(1, "Camry", brand1);
        model2 = new Model(2, "X5", brand2);
        fuel1 = new Fuel(1, "Petrol");
        fuel2 = new Fuel(2, "Diesel");
        Engine engine = new Engine(1, 2.5, fuel1, 180);
        color1 = new Color(1, "Black");
        color2 = new Color(2, "White");
        user = new User(1, "login@user", "pass", "Test User", "UTC", List.of());
        user2 = new User(2, "logi2n@user", "pass", "Test User2", "UTC", List.of());

        car = new Car(null, "VIN0", brand1, model1, engine, color1, null);
        Car car1 = new Car(1, "VIN1", brand1, model1, engine, color1, null);
        Car car2 = new Car(2, "VIN2", brand2, model2, engine, color1, null);
        Car car3 = new Car(3, "VIN3", brand2, model2, engine, color2, null);

        postWithPhoto = new Post();
        postWithPhoto.setId(1);
        postWithPhoto.setCar(car1);
        postWithPhoto.setDescription("С фото");
        postWithPhoto.setPhoto("/photo.jpg");
        postWithPhoto.setSold(false);
        postWithPhoto.setUser(user);
        postWithPhoto.setCreated(LocalDateTime.now());

        postWithoutPhoto = new Post();
        postWithoutPhoto.setId(2);
        postWithoutPhoto.setDescription("Без фото");
        postWithoutPhoto.setPhoto(null);
        postWithoutPhoto.setSold(false);
        postWithoutPhoto.setCar(car2);
        postWithoutPhoto.setUser(user);
        postWithoutPhoto.setCreated(LocalDateTime.now());

        outOfLastDayPost = new Post();
        outOfLastDayPost.setId(3);
        outOfLastDayPost.setDescription("Старый пост");
        outOfLastDayPost.setPhoto(null);
        outOfLastDayPost.setSold(false);
        outOfLastDayPost.setCar(car3);
        outOfLastDayPost.setUser(user);

        outOfLastDayPost.setCreated(LocalDateTime.of(2000, 1, 1, 1, 1));
    }

    @Test
    public void whenGetAllThenReceiveAllList() {
        List<Post> expected = List.of(postWithPhoto, postWithoutPhoto, outOfLastDayPost);
        when(postService.findAll()).thenReturn(expected);
        ConcurrentModel model = new ConcurrentModel();

        String view = postController.getAll(model);
        assertThat(view).isEqualTo("posts/list");

        List<Post> actualPost = (List<Post>) model.getAttribute("posts");

        assertThat(actualPost).hasSize(3).extracting(Post::getDescription)
                .containsExactly("С фото", "Без фото", "Старый пост");

        assertThat(model.getAttribute("filter")).isEqualTo("all");
    }

    @Test
    public void whenGetCreatePageThenReturnViewWithCatalogs() {
        ConcurrentModel model = new ConcurrentModel();
        List<Brand> brandsExpected = List.of(brand1, brand2);
        List<Color> colorsExpected = List.of(color1, color2);
        List<Fuel> fuelsExpected = List.of(fuel1, fuel2);

        when(brandService.findAll()).thenReturn(brandsExpected);
        when(colorService.findAll()).thenReturn(colorsExpected);
        when(fuelService.findAll()).thenReturn(fuelsExpected);

        String view = postController.createForm(model);
        assertThat(view).isEqualTo("posts/create");
        List<Brand> actualBrands = (List<Brand>) model.getAttribute("brands");
        List<Color> actualColors = (List<Color>) model.getAttribute("colors");
        List<Fuel> actualFuels = (List<Fuel>) model.getAttribute("fuels");
        assertThat(actualBrands).hasSize(2).extracting(Brand::getName).containsExactly("Toyota", "BMW");
        assertThat(actualColors).hasSize(2).extracting(Color::getName).containsExactly("Black", "White");
        assertThat(actualFuels).hasSize(2).extracting(Fuel::getName).containsExactly("Petrol", "Diesel");
    }

    @Test
    public void whenCreatePostThenRedirectToPosts() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user);
        PostForm postForm = new PostForm();

        String view = postController.create(postForm, session);

        assertThat(view).isEqualTo("redirect:/posts");

        verify(postFacade).createFromForm(postForm, user);
    }

    @Test
    public void whenCreatePostWithoutUserThenRedirectToLogin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", null);
        PostForm postForm = new PostForm();

        String view = postController.create(postForm, session);

        assertThat(view).isEqualTo("redirect:/users/login");

        verify(postFacade, never()).createFromForm(any(), any());
    }

    @Test
    public void whenGetViewPageByIdIfRequestorIsAuthor() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user);

        ConcurrentModel model = new ConcurrentModel();

        when(postService.findById(1)).thenReturn(Optional.of(postWithPhoto));

        String view = postController.getViewPageById(1, model, session);
        assertThat(view).isEqualTo("posts/view");

        assertThat((Post) model.getAttribute("post"))
                .extracting(Post::getDescription)
                .isEqualTo("С фото");

        assertThat((Boolean) model.getAttribute("isAuthor")).isTrue();
    }

    @Test
    public void whenGetViewPageByIdIfRequesterIsNotAuthor() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user2);

        ConcurrentModel model = new ConcurrentModel();

        when(postService.findById(1)).thenReturn(Optional.of(postWithPhoto));

        String view = postController.getViewPageById(1, model, session);
        assertThat(view).isEqualTo("posts/view");

        assertThat((Post) model.getAttribute("post"))
                .extracting(Post::getDescription)
                .isEqualTo("С фото");

        assertThat((Boolean) model.getAttribute("isAuthor")).isFalse();
    }

    @Test
    public void whenMarkAsSoldThenFlagTrue() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user);

        when(postService.findById(1)).thenReturn(Optional.of(postWithPhoto));

        RedirectAttributesModelMap redirectAttrs = new RedirectAttributesModelMap();

        String view = postController.markAsSold(1, session, redirectAttrs);

        assertThat(view).isEqualTo("redirect:/posts/1");
        verify(postService).setSold(1, true);
        assertThat(redirectAttrs.getFlashAttributes().get("success")).isEqualTo("Отмечено как проданное");
    }

    @Test
    public void whenMarkAsUnsoldThenFlagFalse() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user);

        when(postService.findById(1)).thenReturn(Optional.of(postWithPhoto));

        RedirectAttributesModelMap redirectAttrs = new RedirectAttributesModelMap();

        String view = postController.markAsUnsold(1, session, redirectAttrs);

        assertThat(view).isEqualTo("redirect:/posts/1");
        verify(postService).setSold(1, false);
        assertThat(redirectAttrs.getFlashAttributes().get("success")).isEqualTo("Возвращено в продажу");
    }

    @Test
    public void whenGetEditPageByIdThenReceiveEditPage() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user);

        ConcurrentModel model = new ConcurrentModel();

        when(postService.findById(1)).thenReturn(Optional.of(postWithPhoto));
        when(brandService.findAll()).thenReturn(List.of(brand1, brand2));
        when(colorService.findAll()).thenReturn(List.of(color1, color2));
        when(fuelService.findAll()).thenReturn(List.of(fuel1, fuel2));

        String view = postController.getEditPageById(1, model, session);
        assertThat(view).isEqualTo("posts/edit");

        assertThat((Post) model.getAttribute("post"))
                .extracting(Post::getDescription)
                .isEqualTo("С фото");

        assertThat((Boolean) model.getAttribute("isAuthor")).isTrue();
    }

    @Test
    public void whenEditThenReceiveUpdatePostAndRedirect() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user);

        when(postService.findById(1)).thenReturn(Optional.of(postWithPhoto));

        PostForm postForm = new PostForm();
        postForm.setDescription("Новое описание");
        postForm.setBrandId(2);
        postForm.setModelId(2);
        postForm.setVin("NEW_VIN01234567789");
        postForm.setFuelId(2);
        postForm.setVolume(2.0D);
        postForm.setHorsePower(200);
        postForm.setColorId(2);

        when(fuelService.findById(2)).thenReturn(Optional.of(fuel2));
        when(brandService.findById(2)).thenReturn(Optional.of(brand2));
        when(colorService.findById(2)).thenReturn(Optional.of(color2));
        when(modelService.findById(2)).thenReturn(Optional.of(model2));

        RedirectAttributesModelMap redirectAttrs = new RedirectAttributesModelMap();

        String view = postController.edit(1, postForm, session, redirectAttrs);

        assertThat(view).isEqualTo("redirect:/posts/1");
        assertThat(redirectAttrs.getFlashAttributes().get("success")).isEqualTo("Объявление обновлено");

        assertThat(postWithPhoto.getDescription()).isEqualTo("Новое описание");

        verify(postFacade).update(postWithPhoto, postWithPhoto.getCar(), postWithPhoto.getCar().getEngine());

        assertThat(postWithPhoto.getCar().getVin()).isEqualTo("NEW_VIN01234567789");
        assertThat(postWithPhoto.getCar().getBrand()).isEqualTo(brand2);
        assertThat(postWithPhoto.getCar().getBrand().getId()).isEqualTo(2);
        assertThat(postWithPhoto.getCar().getModel()).isEqualTo(model2);
        assertThat(postWithPhoto.getCar().getColor()).isEqualTo(color2);
        assertThat(postWithPhoto.getCar().getColor().getId()).isEqualTo(2);

        assertThat(postWithPhoto.getCar().getEngine().getFuel()).isEqualTo(fuel2);
        assertThat(postWithPhoto.getCar().getEngine().getVolume()).isEqualTo(2.0D);
        assertThat(postWithPhoto.getCar().getEngine().getHorsePower()).isEqualTo(200);
    }

    @Test
    public void whenGetLastDayList() {
        ConcurrentModel model = new ConcurrentModel();

        when(postService.findLastDay()).thenReturn(List.of(postWithPhoto, postWithoutPhoto));

        String view = postController.getLastDayList(model);

        assertThat(view).isEqualTo("posts/list");
        assertThat((List<Post>) model.getAttribute("posts"))
                .hasSize(2).extracting(Post::getDescription).containsExactly("С фото", "Без фото");
        assertThat(model.getAttribute("filter")).isEqualTo("last-day");
    }

    @Test
    public void whenGetWithPhotoThenReceiveWithPhoto() {
        ConcurrentModel model = new ConcurrentModel();

        when(postService.findWithPhoto()).thenReturn(List.of(postWithPhoto));

        String view = postController.getWithPhoto(model);

        assertThat(view).isEqualTo("posts/list");
        assertThat((List<Post>) model.getAttribute("posts"))
                .hasSize(1).extracting(Post::getPhoto).containsExactly("/photo.jpg");
        assertThat(model.getAttribute("filter")).isEqualTo("with-photo");
    }
}