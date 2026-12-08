package vn.iotstar;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class ProductApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void staticAjaxPagesReturnOk() throws Exception {
        mockMvc.perform(get("/index.html")).andExpect(status().isOk());
        mockMvc.perform(get("/categories.html")).andExpect(status().isOk());
        mockMvc.perform(get("/products.html")).andExpect(status().isOk());
    }

    @Test
    void productCrudLifecycleWorks() throws Exception {
        // 1. Create Category for Product
        MvcResult catResult = mockMvc.perform(multipart("/api/category/addCategory")
                        .param("categoryName", "Dien thoai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is(true)))
                .andReturn();

        JsonNode catJson = objectMapper.readTree(catResult.getResponse().getContentAsString());
        Long categoryId = catJson.get("body").get("categoryId").asLong();

        // 2. Add Product
        MockMultipartFile imageFile = new MockMultipartFile(
                "imageFile", "phone.png", "image/png", "dummy-product-image".getBytes());

        MvcResult addResult = mockMvc.perform(multipart("/api/product/addProduct")
                        .file(imageFile)
                        .param("productName", "iPhone 15")
                        .param("unitPrice", "25000000")
                        .param("discount", "10")
                        .param("description", "Smartphone moi")
                        .param("categoryId", categoryId.toString())
                        .param("quantity", "50")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is(true)))
                .andExpect(jsonPath("$.body.productName", is("iPhone 15")))
                .andExpect(jsonPath("$.body.category.categoryId", is(categoryId.intValue())))
                .andReturn();

        JsonNode addJson = objectMapper.readTree(addResult.getResponse().getContentAsString());
        Long productId = addJson.get("body").get("productId").asLong();
        String savedImage = addJson.get("body").get("images").asText();

        // 3. Duplicate Product Name returns 400
        mockMvc.perform(multipart("/api/product/addProduct")
                        .param("productName", "iPhone 15")
                        .param("unitPrice", "25000000")
                        .param("discount", "10")
                        .param("description", "Smartphone moi")
                        .param("categoryId", categoryId.toString())
                        .param("quantity", "50")
                        .param("status", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(false)));

        // 4. Serve uploaded image
        mockMvc.perform(get("/admin/products/images/" + savedImage))
                .andExpect(status().isOk());

        // 5. Get All Product
        mockMvc.perform(get("/api/product"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is(true)));

        // 6. Get Product by Id
        mockMvc.perform(post("/api/product/getProduct")
                        .param("id", productId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is(true)))
                .andExpect(jsonPath("$.body.productName", is("iPhone 15")));

        // 7. Update Product
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/product/updateProduct")
                        .param("productId", productId.toString())
                        .param("productName", "iPhone 15 Pro")
                        .param("unitPrice", "30000000")
                        .param("discount", "5")
                        .param("description", "Ban Pro")
                        .param("categoryId", categoryId.toString())
                        .param("quantity", "20")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is(true)))
                .andExpect(jsonPath("$.body.productName", is("iPhone 15 Pro")));

        // 8. Delete Product
        mockMvc.perform(delete("/api/product/deleteProduct")
                        .param("productId", productId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is(true)));

        // 9. Cleanup Category
        mockMvc.perform(delete("/api/category/deleteCategory")
                        .param("categoryId", categoryId.toString()))
                .andExpect(status().isOk());
    }
}
